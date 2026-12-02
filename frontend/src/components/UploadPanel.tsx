import { useRef, useState, type DragEvent } from 'react';
import { Link } from 'react-router-dom';
import { uploadInvoice } from '../api/invoices';
import type { InvoiceDetail } from '../api/types';
import { useClerk } from '../lib/clerk';
import { formatFileSize } from '../lib/format';
import { errorText } from './ErrorNotice';
import { StatusTag } from './StatusTag';

const MAX_BYTES = 10 * 1024 * 1024;
const ACCEPTED = ['application/pdf', 'image/png', 'image/jpeg'];

type QueueItem =
  | { key: string; file: File; state: 'waiting' }
  | { key: string; file: File; state: 'reading' }
  | { key: string; file: File; state: 'done'; invoice: InvoiceDetail }
  | { key: string; file: File; state: 'failed'; message: string };

/**
 * Drop one or many invoices. They are sent one at a time: each takes a few seconds
 * while the AI reads it, and the free AI tier only allows a few requests per minute.
 */
export function UploadPanel({ onUploaded }: { onUploaded: () => void }) {
  const { name } = useClerk();
  const [queue, setQueue] = useState<QueueItem[]>([]);
  const [dragging, setDragging] = useState(false);
  const busy = useRef(false);
  const inputRef = useRef<HTMLInputElement>(null);

  const clerkName = name.trim();
  const canUpload = clerkName.length > 0;

  const update = (key: string, item: QueueItem) =>
    setQueue((items) => items.map((i) => (i.key === key ? item : i)));

  const processQueue = async (items: QueueItem[]) => {
    if (busy.current) return;
    busy.current = true;
    for (const item of items) {
      if (item.state !== 'waiting') continue;
      update(item.key, { key: item.key, file: item.file, state: 'reading' });
      try {
        const invoice = await uploadInvoice(item.file, clerkName);
        update(item.key, { key: item.key, file: item.file, state: 'done', invoice });
        onUploaded();
      } catch (error) {
        update(item.key, { key: item.key, file: item.file, state: 'failed', message: errorText(error).detail });
      }
    }
    busy.current = false;
  };

  const addFiles = (files: FileList | null) => {
    if (!files || files.length === 0 || !canUpload) return;
    const added: QueueItem[] = Array.from(files).map((file, index) => {
      const key = `${Date.now()}-${index}-${file.name}`;
      if (!ACCEPTED.includes(file.type) && !/\.(pdf|png|jpe?g)$/i.test(file.name)) {
        return { key, file, state: 'failed', message: 'Only PDF, PNG and JPEG files can be checked.' };
      }
      if (file.size > MAX_BYTES) {
        return { key, file, state: 'failed', message: `This file is ${formatFileSize(file.size)}. The limit is 10 MB.` };
      }
      return { key, file, state: 'waiting' };
    });
    setQueue((items) => [...added, ...items]);
    void processQueue(added);
  };

  const onDrop = (event: DragEvent<HTMLLabelElement>) => {
    event.preventDefault();
    setDragging(false);
    addFiles(event.dataTransfer.files);
  };

  return (
    <section className="upload" aria-labelledby="upload-heading">
      <h2 id="upload-heading" className="section-title">Add invoices</h2>

      <label
        className={`dropzone${dragging ? ' dropzone--active' : ''}${canUpload ? '' : ' dropzone--disabled'}`}
        onDragOver={(e) => {
          e.preventDefault();
          if (canUpload) setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={onDrop}
      >
        <input
          ref={inputRef}
          type="file"
          accept=".pdf,.png,.jpg,.jpeg,application/pdf,image/png,image/jpeg"
          multiple
          disabled={!canUpload}
          className="visually-hidden"
          onChange={(e) => {
            addFiles(e.target.files);
            e.target.value = '';
          }}
        />
        <span className="dropzone__main">
          {canUpload ? 'Drop invoices here, or choose files' : 'Enter your name at the top to add invoices'}
        </span>
        <span className="dropzone__hint">PDF, scan or photo, up to 10 MB each</span>
      </label>

      {queue.length > 0 && (
        <ul className="queue" aria-live="polite">
          {queue.map((item) => (
            <li key={item.key} className={`queue__item queue__item--${item.state}`}>
              <span className="queue__name" title={item.file.name}>
                {item.file.name}
              </span>
              {item.state === 'waiting' && <span className="queue__state">Waiting</span>}
              {item.state === 'reading' && (
                <span className="queue__state queue__state--busy">Reading with AI…</span>
              )}
              {item.state === 'done' && (
                <span className="queue__state">
                  <StatusTag status={item.invoice.status} />
                  <Link to={`/invoices/${item.invoice.id}`}>Review</Link>
                </span>
              )}
              {item.state === 'failed' && <span className="queue__error">{item.message}</span>}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
