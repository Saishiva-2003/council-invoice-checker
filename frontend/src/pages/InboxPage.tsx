import { useCallback, useEffect, useState } from 'react';
import { listInvoices } from '../api/invoices';
import type { InvoiceStatus, InvoiceSummary } from '../api/types';
import { ErrorNotice } from '../components/ErrorNotice';
import { InvoiceTable } from '../components/InvoiceTable';
import { UploadPanel } from '../components/UploadPanel';

const FILTERS: { label: string; status: InvoiceStatus | null }[] = [
  { label: 'All', status: null },
  { label: 'Needs a look', status: 'NEEDS_REVIEW' },
  { label: 'Blocked', status: 'BLOCKED' },
  { label: "Couldn't read", status: 'EXTRACTION_FAILED' },
  { label: 'Ready to approve', status: 'READY_FOR_APPROVAL' },
  { label: 'Approved', status: 'APPROVED' },
  { label: 'Rejected', status: 'REJECTED' },
];

const EMPTY_TEXT: Record<string, string> = {
  all: 'No invoices yet. Add one on the left to see what the AI reads from it.',
  NEEDS_REVIEW: 'Nothing needs a look right now.',
  BLOCKED: 'No blocked invoices.',
  EXTRACTION_FAILED: 'Every document was read.',
  READY_FOR_APPROVAL: 'No invoices are waiting for approval.',
  APPROVED: 'No invoices have been approved yet.',
  REJECTED: 'No invoices have been rejected.',
};

export function InboxPage() {
  const [filter, setFilter] = useState<InvoiceStatus | null>(null);
  const [invoices, setInvoices] = useState<InvoiceSummary[] | null>(null);
  const [total, setTotal] = useState(0);
  const [error, setError] = useState<unknown>(null);

  const load = useCallback(() => {
    setError(null);
    listInvoices(filter)
      .then((page) => {
        setInvoices(page.content);
        setTotal(page.totalElements);
      })
      .catch(setError);
  }, [filter]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <main className="inbox">
      <UploadPanel onUploaded={load} />

      <section className="inbox__list" aria-labelledby="list-heading">
        <div className="inbox__list-head">
          <h2 id="list-heading" className="section-title">
            Invoices
          </h2>
          {invoices && invoices.length > 0 && (
            <span className="muted">
              Showing {invoices.length} of {total}
            </span>
          )}
        </div>

        <div className="filters" role="group" aria-label="Show invoices">
          {FILTERS.map((f) => (
            <button
              key={f.label}
              type="button"
              className="filter"
              aria-pressed={filter === f.status}
              onClick={() => setFilter(f.status)}
            >
              {f.label}
            </button>
          ))}
        </div>

        {error ? (
          <ErrorNotice error={error} onRetry={load} />
        ) : invoices === null ? (
          <p className="muted">Loading invoices…</p>
        ) : invoices.length === 0 ? (
          <p className="empty">{EMPTY_TEXT[filter ?? 'all']}</p>
        ) : (
          <InvoiceTable invoices={invoices} />
        )}
      </section>
    </main>
  );
}
