import { documentUrl } from '../../api/invoices';
import type { InvoiceDetail } from '../../api/types';
import { formatFileSize } from '../../lib/format';

/** The original document, always beside the extracted values so the clerk can compare. */
export function DocumentPane({ invoice }: { invoice: InvoiceDetail }) {
  const url = documentUrl(invoice.id);
  const isPdf = invoice.contentType === 'application/pdf';

  return (
    <section className="document" aria-label="Original document">
      <div className="document__bar">
        <span className="document__name" title={invoice.originalFilename}>
          {invoice.originalFilename}
        </span>
        <span className="muted">
          {isPdf ? `${invoice.pageCount ?? 1} page${invoice.pageCount === 1 ? '' : 's'}, ` : ''}
          {formatFileSize(invoice.fileSizeBytes)}
        </span>
        <a href={url} target="_blank" rel="noreferrer">
          Open in new tab
        </a>
      </div>
      <div className="document__view">
        {isPdf ? (
          <iframe src={url} title={`Original document: ${invoice.originalFilename}`} />
        ) : (
          <img src={url} alt={`Original document: ${invoice.originalFilename}`} />
        )}
      </div>
    </section>
  );
}
