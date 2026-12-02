import { useCallback, useEffect, useState } from 'react';
import { getAuditTrail } from '../../api/invoices';
import type { AuditEvent } from '../../api/types';
import { formatDateTime } from '../../lib/format';
import { errorText } from '../ErrorNotice';

const FIELD_LABEL: Record<string, string> = {
  vendorName: 'supplier',
  vendorAddress: 'supplier address',
  vendorTaxId: 'VAT number',
  invoiceNumber: 'invoice number',
  poNumber: 'PO number',
  invoiceDate: 'invoice date',
  dueDate: 'due date',
  currency: 'currency',
  subtotal: 'subtotal',
  taxAmount: 'VAT',
  totalAmount: 'total',
  lineItems: 'line items',
  status: 'status',
};

function describe(event: AuditEvent): string {
  switch (event.eventType) {
    case 'UPLOADED':
      return 'Uploaded';
    case 'EXTRACTED':
      return 'Read by AI';
    case 'EXTRACTION_FAILED':
      return "AI couldn't read it";
    case 'FIELD_EDITED':
      return `Changed ${FIELD_LABEL[event.fieldName ?? ''] ?? event.fieldName ?? 'a field'}`;
    case 'VALIDATED':
      return 'Checks run';
    case 'APPROVED':
      return 'Approved';
    case 'REJECTED':
      return 'Rejected';
  }
}

/** Who did what, and when. Loaded when opened, and refreshed after every change (version). */
export function AuditTrail({ invoiceId, version }: { invoiceId: number; version: number }) {
  const [open, setOpen] = useState(false);
  const [events, setEvents] = useState<AuditEvent[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(() => {
    setError(null);
    getAuditTrail(invoiceId)
      .then(setEvents)
      .catch((e: unknown) => setError(errorText(e).detail));
  }, [invoiceId]);

  useEffect(() => {
    if (open) load();
  }, [open, load, version]);

  return (
    <details className="audit" onToggle={(e) => setOpen((e.target as HTMLDetailsElement).open)}>
      <summary className="audit__summary">History</summary>
      {error && <p className="field__message field__message--stop">{error}</p>}
      {open && !events && !error && <p className="muted">Loading…</p>}
      {events && (
        <ol className="audit__list">
          {events.map((event) => (
            <li key={event.id} className="audit__item">
              <time className="audit__time" dateTime={event.createdAt}>
                {formatDateTime(event.createdAt)}
              </time>
              <span className="audit__what">
                {describe(event)}
                {event.eventType === 'FIELD_EDITED' && (
                  <span className="audit__change">
                    {' '}
                    from <q>{event.oldValue ?? 'empty'}</q> to <q>{event.newValue ?? 'empty'}</q>
                  </span>
                )}
                {event.eventType === 'VALIDATED' && event.newValue && (
                  <span className="audit__change"> ({event.note})</span>
                )}
              </span>
              <span className="audit__actor">{event.actor}</span>
              {event.note && event.eventType !== 'VALIDATED' && <span className="audit__note">{event.note}</span>}
            </li>
          ))}
        </ol>
      )}
    </details>
  );
}
