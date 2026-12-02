import { useCallback, useEffect, useMemo, useState, type ChangeEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ApiError } from '../api/client';
import { approveInvoice, getInvoice, rejectInvoice, reprocessInvoice, updateInvoice } from '../api/invoices';
import type { InvoiceDetail } from '../api/types';
import { ErrorNotice, errorText } from '../components/ErrorNotice';
import { AuditTrail } from '../components/review/AuditTrail';
import { DecisionDialog, type DecisionMode } from '../components/review/DecisionDialog';
import { DocumentPane } from '../components/review/DocumentPane';
import { FieldRow } from '../components/review/FieldRow';
import { LineItemsEditor } from '../components/review/LineItemsEditor';
import { Verdict } from '../components/review/Verdict';
import { useClerk } from '../lib/clerk';
import { formatLongDate, formatMoney, parseAmount } from '../lib/format';
import { buildUpdateRequest, formFromInvoice, formsDiffer, type InvoiceForm, type TextField } from '../lib/invoiceForm';
import { FINAL_STATUSES, STATUS_LABEL, issuesFor } from '../lib/status';

const DOCUMENT_TYPE_LABEL: Record<string, string> = {
  INVOICE: 'Invoice',
  CREDIT_NOTE: 'Credit note',
  RECEIPT: 'Receipt',
  STATEMENT: 'Statement',
  OTHER: 'Not an invoice',
};

type Message = { tone: 'ok' | 'stop'; text: string; reload?: boolean } | null;

export function InvoicePage() {
  const { id } = useParams();
  const invoiceId = Number(id);
  const { name } = useClerk();
  const clerkName = name.trim();

  const [invoice, setInvoice] = useState<InvoiceDetail | null>(null);
  const [form, setForm] = useState<InvoiceForm | null>(null);
  const [loadError, setLoadError] = useState<unknown>(null);
  const [inputErrors, setInputErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState<string | null>(null);
  const [message, setMessage] = useState<Message>(null);
  const [decision, setDecision] = useState<DecisionMode | null>(null);

  const show = useCallback((next: InvoiceDetail) => {
    setInvoice(next);
    setForm(formFromInvoice(next));
    setInputErrors({});
  }, []);

  const load = useCallback(() => {
    setLoadError(null);
    setMessage(null);
    getInvoice(invoiceId).then(show).catch(setLoadError);
  }, [invoiceId, show]);

  useEffect(() => {
    if (Number.isFinite(invoiceId)) load();
  }, [invoiceId, load]);

  const savedForm = useMemo(() => (invoice ? formFromInvoice(invoice) : null), [invoice]);
  const dirty = Boolean(form && savedForm && formsDiffer(form, savedForm));

  // Warn before leaving the page with unsaved corrections.
  useEffect(() => {
    if (!dirty) return;
    const handler = (e: BeforeUnloadEvent) => e.preventDefault();
    window.addEventListener('beforeunload', handler);
    return () => window.removeEventListener('beforeunload', handler);
  }, [dirty]);

  if (!Number.isFinite(invoiceId)) {
    return <main className="page-message"><p>That is not a valid invoice address.</p><Link to="/">Back to all invoices</Link></main>;
  }
  if (loadError) {
    return (
      <main className="page-message">
        <ErrorNotice error={loadError} onRetry={load} />
        <Link to="/">Back to all invoices</Link>
      </main>
    );
  }
  if (!invoice || !form) {
    return <main className="page-message"><p className="muted">Loading invoice…</p></main>;
  }

  const readOnly = FINAL_STATUSES.includes(invoice.status);
  const noName = clerkName === '';

  /** Runs an API call, shows the new invoice, or explains what went wrong. */
  const run = async (label: string, action: () => Promise<InvoiceDetail>, success: (r: InvoiceDetail) => string) => {
    if (noName) {
      setMessage({ tone: 'stop', text: 'Enter your name at the top first. It is recorded with every change.' });
      return;
    }
    setBusy(label);
    setMessage(null);
    try {
      const result = await action();
      show(result);
      setMessage({ tone: 'ok', text: success(result) });
      setDecision(null);
    } catch (error) {
      if (error instanceof ApiError && Object.keys(error.fieldErrors).length > 0) {
        setInputErrors(error.fieldErrors);
      }
      const conflict = error instanceof ApiError && error.isConflict;
      setMessage({ tone: 'stop', text: errorText(error).detail, reload: conflict });
      setDecision(null);
      // Approval can re-run the checks and refuse; refresh so the new issues are visible.
      if (error instanceof ApiError && error.status === 409 && !conflict) {
        getInvoice(invoiceId).then(show).catch(() => undefined);
      }
    } finally {
      setBusy(null);
    }
  };

  const save = () => {
    const { request, errors } = buildUpdateRequest(form, invoice.version, clerkName, null);
    if (!request) {
      setInputErrors(errors);
      setMessage({ tone: 'stop', text: 'Some values need fixing before they can be saved.' });
      return;
    }
    void run('save', () => updateInvoice(invoice.id, request), (r) => `Saved. Checks run again: ${STATUS_LABEL[r.status]}.`);
  };

  const setField = (field: TextField) => (e: ChangeEvent<HTMLInputElement>) => {
    setForm({ ...form, [field]: e.target.value });
    if (inputErrors[field]) {
      const { [field]: _removed, ...rest } = inputErrors;
      setInputErrors(rest);
    }
  };

  /** Renders one form field with its tick margin. */
  const field = (fieldName: TextField, label: string, options: { type?: string; inputMode?: 'decimal'; wide?: boolean; maxLength?: number } = {}) => (
    <FieldRow
      id={`field-${fieldName}`}
      label={label}
      issues={issuesFor(invoice.issues, fieldName)}
      inputError={inputErrors[fieldName]}
      isEmpty={form[fieldName].trim() === ''}
    >
      <div className={options.type === 'date' ? 'date-control' : undefined}>
        <input
          id={`field-${fieldName}`}
          type={options.type ?? 'text'}
          inputMode={options.inputMode}
          maxLength={options.maxLength}
          className={`input${options.inputMode ? ' input--num' : ''}`}
          value={form[fieldName]}
          onChange={setField(fieldName)}
          readOnly={readOnly}
          aria-invalid={Boolean(inputErrors[fieldName]) || undefined}
        />
        {/* Browsers show date inputs in the PC's own format (mm/dd or dd/mm); the written-out date removes any doubt. */}
        {options.type === 'date' && form[fieldName] && (
          <span className="date-control__words">{formatLongDate(form[fieldName])}</span>
        )}
      </div>
    </FieldRow>
  );

  // Live arithmetic while the clerk edits: subtotal + VAT vs total.
  const sub = parseAmount(form.subtotal);
  const vat = parseAmount(form.taxAmount);
  const tot = parseAmount(form.totalAmount);
  // Only shown once the clerk edits an amount; before that, the server's checks already say it.
  const amountsEdited =
    savedForm !== null &&
    (form.subtotal !== savedForm.subtotal || form.taxAmount !== savedForm.taxAmount || form.totalAmount !== savedForm.totalAmount);
  const sumCheck =
    amountsEdited && typeof sub === 'number' && typeof tot === 'number'
      ? { expected: sub + (typeof vat === 'number' ? vat : 0), matches: Math.abs(sub + (typeof vat === 'number' ? vat : 0) - tot) <= 0.01 }
      : null;

  const lineErrors = Object.entries(inputErrors).filter(([k]) => k.startsWith('lineItems['));

  return (
    <main className="review">
      <div className="review__top">
        <Link to="/" className="back-link">All invoices</Link>
        <span className="muted">Invoice #{invoice.id}{invoice.aiModel ? `, read by ${invoice.aiModel}` : ''}</span>
      </div>

      <div className="review__panes">
        <DocumentPane invoice={invoice} />

        <div className="review__data">
          <Verdict invoice={invoice} />

          <form
            className="review__form"
            onSubmit={(e) => {
              e.preventDefault();
              if (!readOnly && dirty) save();
            }}
          >
            <fieldset className="group" disabled={busy !== null}>
              <legend className="group-title">Supplier</legend>
              {field('vendorName', 'Name')}
              {field('vendorAddress', 'Address')}
              {field('vendorTaxId', 'VAT number')}
            </fieldset>

            <fieldset className="group" disabled={busy !== null}>
              <legend className="group-title">Invoice</legend>
              <FieldRow
                id="field-documentType"
                label="Document type"
                issues={issuesFor(invoice.issues, 'documentType')}
                isEmpty={!invoice.documentType}
              >
                <output id="field-documentType" className="readout">
                  {invoice.documentType ? DOCUMENT_TYPE_LABEL[invoice.documentType] : 'Unknown'}
                </output>
              </FieldRow>
              {field('invoiceNumber', 'Invoice number')}
              {field('poNumber', 'PO number')}
              {field('invoiceDate', 'Invoice date', { type: 'date' })}
              {field('dueDate', 'Due date', { type: 'date' })}
            </fieldset>

            <fieldset className="group" disabled={busy !== null}>
              <legend className="group-title">Amounts</legend>
              {field('currency', 'Currency', { maxLength: 3 })}
              {field('subtotal', 'Subtotal', { inputMode: 'decimal' })}
              {field('taxAmount', 'VAT', { inputMode: 'decimal' })}
              {field('totalAmount', 'Total', { inputMode: 'decimal' })}
              {sumCheck && (
                <p className={`sum-check${sumCheck.matches ? '' : ' sum-check--off'}`}>
                  Subtotal + VAT = {formatMoney(sumCheck.expected, form.currency || null)}
                  {sumCheck.matches ? ', matches the total.' : ', which does not match the total.'}
                </p>
              )}
            </fieldset>

            <LineItemsEditor
              lines={form.lines}
              currency={form.currency}
              readOnly={readOnly || busy !== null}
              issues={issuesFor(invoice.issues, 'lineItems')}
              onChange={(lines) => setForm({ ...form, lines })}
            />
            {lineErrors.length > 0 && (
              <ul className="field__messages field__messages--block">
                {lineErrors.map(([key, text]) => (
                  <li key={key} className="field__message field__message--stop">
                    {key.replace(/lineItems\[(\d+)\]\.(\w+)/, (_m, i: string, f: string) => `Line ${Number(i) + 1} ${f}`)}: {text}
                  </li>
                ))}
              </ul>
            )}

            <AuditTrail invoiceId={invoice.id} version={invoice.version} />
          </form>
        </div>
      </div>

      <div className="action-bar" role="region" aria-label="Actions">
        <div className="action-bar__message" aria-live="polite">
          {message ? (
            <span className={`action-bar__text action-bar__text--${message.tone}`}>
              {message.text}
              {message.reload && (
                <button type="button" className="button button--quiet" onClick={load}>
                  Reload invoice
                </button>
              )}
            </span>
          ) : readOnly ? (
            <span className="muted">This invoice is {STATUS_LABEL[invoice.status].toLowerCase()} and can no longer be changed.</span>
          ) : dirty ? (
            <span className="action-bar__text">You have unsaved changes. Saving runs every check again.</span>
          ) : null}
        </div>

        {!readOnly && (
          <div className="action-bar__buttons">
            {dirty && (
              <>
                <button type="button" className="button button--quiet" onClick={() => show(invoice)} disabled={busy !== null}>
                  Discard changes
                </button>
                <button type="button" className="button button--primary" onClick={save} disabled={busy !== null}>
                  {busy === 'save' ? 'Saving…' : 'Save changes'}
                </button>
              </>
            )}
            {!dirty && (
              <>
                <button
                  type="button"
                  className="button button--quiet"
                  disabled={busy !== null}
                  onClick={() =>
                    void run('reprocess', () => reprocessInvoice(invoice.id, clerkName), (r) =>
                      r.status === 'EXTRACTION_FAILED' ? 'The AI still could not read it. Try again in a minute.' : `Read again: ${STATUS_LABEL[r.status]}.`,
                    )
                  }
                >
                  {busy === 'reprocess' ? 'Reading with AI…' : 'Re-run AI'}
                </button>
                <button type="button" className="button button--reject" disabled={busy !== null} onClick={() => setDecision('reject')}>
                  Reject
                </button>
                <button
                  type="button"
                  className="button button--approve"
                  disabled={busy !== null || !invoice.approvable}
                  title={invoice.approvable ? undefined : 'Only invoices that are ready, or that need a look, can be approved'}
                  onClick={() => setDecision('approve')}
                >
                  Approve
                </button>
              </>
            )}
          </div>
        )}
      </div>

      <DecisionDialog
        mode={decision}
        noteRequired={invoice.status === 'NEEDS_REVIEW'}
        clerkName={clerkName || 'you'}
        busy={busy === 'decision'}
        onCancel={() => setDecision(null)}
        onConfirm={(note) => {
          const body = { version: invoice.version, actor: clerkName, note: note || null };
          if (decision === 'approve') {
            void run('decision', () => approveInvoice(invoice.id, body), () => 'Approved.');
          } else {
            void run('decision', () => rejectInvoice(invoice.id, body), () => 'Rejected.');
          }
        }}
      />
    </main>
  );
}
