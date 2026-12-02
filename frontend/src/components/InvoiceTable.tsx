import { useNavigate } from 'react-router-dom';
import type { InvoiceSummary } from '../api/types';
import { formatDate, formatDateTime, formatMoney } from '../lib/format';
import { StatusTag } from './StatusTag';

export function InvoiceTable({ invoices }: { invoices: InvoiceSummary[] }) {
  const navigate = useNavigate();

  return (
    <div className="table-wrap">
      <table className="invoice-table">
        <thead>
          <tr>
            <th scope="col">Status</th>
            <th scope="col">Supplier</th>
            <th scope="col">Invoice no.</th>
            <th scope="col">Invoice date</th>
            <th scope="col" className="num">Total</th>
            <th scope="col">Uploaded</th>
          </tr>
        </thead>
        <tbody>
          {invoices.map((invoice) => (
            <tr
              key={invoice.id}
              onClick={() => navigate(`/invoices/${invoice.id}`)}
              className="invoice-table__row"
            >
              <td>
                <StatusTag status={invoice.status} />
              </td>
              <td>
                {/* A real link keeps keyboard and screen-reader access; the row click is a shortcut. */}
                <a
                  href={`/invoices/${invoice.id}`}
                  onClick={(e) => {
                    e.preventDefault();
                    navigate(`/invoices/${invoice.id}`);
                  }}
                  className="invoice-table__supplier"
                >
                  {invoice.vendorName ?? <span className="muted">{invoice.originalFilename}</span>}
                </a>
              </td>
              <td>{invoice.invoiceNumber ?? <span className="muted">Not found</span>}</td>
              <td>{formatDate(invoice.invoiceDate)}</td>
              <td className="num">{formatMoney(invoice.totalAmount, invoice.currency)}</td>
              <td className="muted">{formatDateTime(invoice.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
