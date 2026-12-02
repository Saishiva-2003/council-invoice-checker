import type { InvoiceStatus } from '../api/types';
import { STATUS_LABEL, STATUS_TONE } from '../lib/status';
import { Mark } from './Mark';

export function StatusTag({ status }: { status: InvoiceStatus }) {
  const tone = STATUS_TONE[status];
  return (
    <span className={`status-tag status-tag--${tone}`}>
      <Mark tone={tone} size={14} />
      {STATUS_LABEL[status]}
    </span>
  );
}
