import type { ValidationIssue } from '../../api/types';
import { emptyLine, type LineForm } from '../../lib/invoiceForm';
import { formatMoney, parseAmount } from '../../lib/format';
import { worstSeverity } from '../../lib/status';
import { Mark } from '../Mark';

interface LineItemsEditorProps {
  lines: LineForm[];
  currency: string;
  readOnly: boolean;
  issues: ValidationIssue[];
  onChange: (lines: LineForm[]) => void;
}

const COLUMNS: { key: keyof Omit<LineForm, 'key'>; label: string; numeric: boolean }[] = [
  { key: 'description', label: 'Description', numeric: false },
  { key: 'quantity', label: 'Qty', numeric: true },
  { key: 'unitPrice', label: 'Unit price', numeric: true },
  { key: 'taxRate', label: 'VAT %', numeric: true },
  { key: 'lineTotal', label: 'Line total', numeric: true },
];

/** qty x price vs the printed line total; shown live while the clerk edits. */
function lineMismatch(line: LineForm): number | null {
  const q = parseAmount(line.quantity);
  const p = parseAmount(line.unitPrice);
  const t = parseAmount(line.lineTotal);
  if (typeof q !== 'number' || typeof p !== 'number' || typeof t !== 'number') return null;
  const expected = Math.round(q * p * 100) / 100;
  return Math.abs(expected - t) > 0.01 ? expected : null;
}

export function LineItemsEditor({ lines, currency, readOnly, issues, onChange }: LineItemsEditorProps) {
  const worst = worstSeverity(issues);
  const sum = lines.reduce((acc, l) => {
    const t = parseAmount(l.lineTotal);
    return typeof t === 'number' ? acc + t : acc;
  }, 0);

  const setCell = (index: number, key: keyof Omit<LineForm, 'key'>, value: string) =>
    onChange(lines.map((l, i) => (i === index ? { ...l, [key]: value } : l)));

  return (
    <section className="lines" aria-labelledby="lines-heading">
      <div className="lines__head">
        <h3 id="lines-heading" className="group-title">
          Line items
        </h3>
        {worst && (
          <Mark tone={worst === 'ERROR' ? 'stop' : worst === 'WARNING' ? 'warn' : 'ok'} title="Line items need a look" />
        )}
      </div>

      {issues.length > 0 && (
        <ul className="field__messages field__messages--block">
          {issues.map((issue) => (
            <li key={issue.ruleCode + issue.message} className={`field__message field__message--${issue.severity === 'ERROR' ? 'stop' : issue.severity === 'WARNING' ? 'warn' : 'ok'}`}>
              {issue.message}
            </li>
          ))}
        </ul>
      )}

      {lines.length === 0 ? (
        <p className="muted lines__empty">No line items were found on this document.</p>
      ) : (
        <div className="table-wrap">
          <table className="lines-table">
            <thead>
              <tr>
                <th scope="col" className="lines-table__no">
                  <span className="visually-hidden">Line</span>
                </th>
                {COLUMNS.map((c) => (
                  <th key={c.key} scope="col" className={c.numeric ? 'num' : undefined}>
                    {c.label}
                  </th>
                ))}
                {!readOnly && (
                  <th scope="col">
                    <span className="visually-hidden">Remove</span>
                  </th>
                )}
              </tr>
            </thead>
            <tbody>
              {lines.map((line, index) => {
                const expected = lineMismatch(line);
                return (
                  <tr key={line.key} className={expected !== null ? 'lines-table__row--warn' : undefined}>
                    <td className="lines-table__no">{index + 1}</td>
                    {COLUMNS.map((c) => (
                      <td key={c.key} className={c.numeric ? 'num' : undefined}>
                        {readOnly ? (
                          <span>{line[c.key]}</span>
                        ) : (
                          <input
                            type="text"
                            inputMode={c.numeric ? 'decimal' : undefined}
                            value={line[c.key]}
                            aria-label={`Line ${index + 1} ${c.label}`}
                            onChange={(e) => setCell(index, c.key, e.target.value)}
                            className={c.numeric ? 'input input--num' : 'input'}
                          />
                        )}
                        {c.key === 'lineTotal' && expected !== null && (
                          <span className="lines-table__hint">Qty × price = {expected.toFixed(2)}</span>
                        )}
                      </td>
                    ))}
                    {!readOnly && (
                      <td>
                        <button
                          type="button"
                          className="icon-button"
                          aria-label={`Remove line ${index + 1}`}
                          onClick={() => onChange(lines.filter((_, i) => i !== index))}
                        >
                          ×
                        </button>
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
            <tfoot>
              <tr>
                <td />
                <th scope="row" colSpan={4} className="num">
                  Lines add up to
                </th>
                <td className="num lines-table__sum">{formatMoney(sum, currency || null)}</td>
                {!readOnly && <td />}
              </tr>
            </tfoot>
          </table>
        </div>
      )}

      {!readOnly && (
        <button type="button" className="button button--quiet" onClick={() => onChange([...lines, emptyLine()])}>
          Add a line
        </button>
      )}
    </section>
  );
}
