import type { InvoiceDetail, ValidationIssue } from '../../api/types';
import { formatDateTime } from '../../lib/format';
import { STATUS_LABEL, STATUS_TONE, countBySeverity, plural } from '../../lib/status';
import { Mark } from '../Mark';

/** Field names that have their own row on the form; everything else is a "general" issue. */
const FIELD_NAMES = new Set([
  'vendorName', 'vendorAddress', 'vendorTaxId', 'invoiceNumber', 'poNumber', 'invoiceDate',
  'dueDate', 'currency', 'subtotal', 'taxAmount', 'totalAmount', 'lineItems', 'documentType',
]);

const FIELD_LABEL: Record<string, string> = {
  vendorName: 'Supplier name', vendorAddress: 'Supplier address', vendorTaxId: 'VAT number',
  invoiceNumber: 'Invoice number', poNumber: 'PO number', invoiceDate: 'Invoice date', dueDate: 'Due date',
  currency: 'Currency', subtotal: 'Subtotal', taxAmount: 'VAT', totalAmount: 'Total',
  lineItems: 'Line items', documentType: 'Document type',
};

/** Fields with an error or warning, worst first, so the clerk can jump straight to them. */
function markedFields(issues: ValidationIssue[]): { field: string; severity: 'ERROR' | 'WARNING' }[] {
  const worst = new Map<string, 'ERROR' | 'WARNING'>();
  for (const issue of issues) {
    if (!issue.fieldName || !FIELD_NAMES.has(issue.fieldName) || issue.severity === 'INFO') continue;
    if (worst.get(issue.fieldName) !== 'ERROR') worst.set(issue.fieldName, issue.severity);
  }
  return [...worst.entries()]
    .map(([field, severity]) => ({ field, severity }))
    .sort((a, b) => (a.severity === b.severity ? 0 : a.severity === 'ERROR' ? -1 : 1));
}

function goToField(field: string) {
  const target = document.getElementById(field === 'lineItems' ? 'lines-heading' : `field-${field}`);
  if (!target) return;
  target.scrollIntoView({ behavior: 'smooth', block: 'center' });
  if (target instanceof HTMLInputElement) target.focus({ preventScroll: true });
}

export function generalIssues(issues: ValidationIssue[]): ValidationIssue[] {
  return issues.filter((i) => !i.fieldName || !FIELD_NAMES.has(i.fieldName));
}

function explanation(invoice: InvoiceDetail): string {
  const errors = countBySeverity(invoice.issues, 'ERROR');
  const warnings = countBySeverity(invoice.issues, 'WARNING');
  switch (invoice.status) {
    case 'READY_FOR_APPROVAL':
      return 'Every check passed. Compare the ticked fields with the document, then approve.';
    case 'NEEDS_REVIEW':
      return `${plural(warnings, 'warning')}. Check the marked fields against the document. Approving needs a note saying what you checked.`;
    case 'BLOCKED':
      return `${plural(errors, 'problem')} must be fixed before this can be approved. Correct the fields and save, or reject the invoice.`;
    case 'EXTRACTION_FAILED':
      return 'The AI could not read this document. Use Re-run AI, or type the details from the document and save.';
    case 'UPLOADED':
      return 'This document is still being processed.';
    case 'APPROVED':
      return `Approved by ${invoice.reviewedBy ?? 'unknown'} on ${formatDateTime(invoice.reviewedAt)}.`;
    case 'REJECTED':
      return `Rejected by ${invoice.reviewedBy ?? 'unknown'} on ${formatDateTime(invoice.reviewedAt)}.`;
  }
}

export function Verdict({ invoice }: { invoice: InvoiceDetail }) {
  const tone = STATUS_TONE[invoice.status];
  const general = generalIssues(invoice.issues);
  const marked = markedFields(invoice.issues);
  // The backend appends the raw AI answer after a blank line; the clerk only needs the first part.
  const aiError = invoice.extractionError?.split('\n\n')[0];

  return (
    <section className={`verdict verdict--${tone}`} aria-live="polite">
      <div className="verdict__head">
        <Mark tone={tone} size={28} />
        <h1 className="verdict__title">{STATUS_LABEL[invoice.status]}</h1>
      </div>
      <p className="verdict__text">{explanation(invoice)}</p>

      {invoice.status === 'EXTRACTION_FAILED' && aiError && <p className="verdict__detail">{aiError}</p>}
      {invoice.reviewNote && (invoice.status === 'APPROVED' || invoice.status === 'REJECTED') && (
        <p className="verdict__detail">
          <q>{invoice.reviewNote}</q>
        </p>
      )}

      {marked.length > 0 && (
        <div className="verdict__jump">
          <span>Marked below:</span>
          {marked.map(({ field, severity }) => (
            <button
              key={field}
              type="button"
              className={`jump jump--${severity === 'ERROR' ? 'stop' : 'warn'}`}
              onClick={() => goToField(field)}
            >
              {FIELD_LABEL[field] ?? field}
            </button>
          ))}
        </div>
      )}

      {general.length > 0 && (
        <ul className="verdict__issues">
          {general.map((issue) => (
            <li key={issue.ruleCode + issue.message} className={`verdict__issue verdict__issue--${issue.severity.toLowerCase()}`}>
              {issue.message}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
