import { useEffect, useRef, useState } from 'react';

export type DecisionMode = 'approve' | 'reject';

interface DecisionDialogProps {
  mode: DecisionMode | null;
  noteRequired: boolean;
  clerkName: string;
  busy: boolean;
  onConfirm: (note: string) => void;
  onCancel: () => void;
}

/** Asks for the note/reason before approving or rejecting. Uses the native <dialog> for focus handling. */
export function DecisionDialog({ mode, noteRequired, clerkName, busy, onConfirm, onCancel }: DecisionDialogProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const [note, setNote] = useState('');
  const [showError, setShowError] = useState(false);

  useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return;
    if (mode && !dialog.open) {
      setNote('');
      setShowError(false);
      dialog.showModal();
    } else if (!mode && dialog.open) {
      dialog.close();
    }
  }, [mode]);

  const isApprove = mode === 'approve';
  const required = isApprove ? noteRequired : true;

  const submit = () => {
    if (required && note.trim() === '') {
      setShowError(true);
      return;
    }
    onConfirm(note.trim());
  };

  return (
    <dialog
      ref={ref}
      className="dialog"
      aria-labelledby="decision-title"
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) onCancel();
      }}
    >
      <form
        method="dialog"
        onSubmit={(e) => {
          e.preventDefault();
          submit();
        }}
      >
        <h2 id="decision-title" className="dialog__title">
          {isApprove ? 'Approve this invoice' : 'Reject this invoice'}
        </h2>
        <p className="dialog__body">
          {isApprove
            ? `It will be marked as approved for payment by ${clerkName}.`
            : `It will be marked as rejected by ${clerkName} and can no longer be paid or edited.`}
        </p>

        <label className="dialog__label" htmlFor="decision-note">
          {isApprove
            ? noteRequired
              ? 'What did you check? (required, because this invoice needed a look)'
              : 'Note (optional)'
            : 'Reason for rejecting (required)'}
        </label>
        <textarea
          id="decision-note"
          className="input dialog__note"
          rows={3}
          maxLength={1000}
          value={note}
          onChange={(e) => {
            setNote(e.target.value);
            setShowError(false);
          }}
          aria-invalid={showError}
          aria-describedby={showError ? 'decision-note-error' : undefined}
          placeholder={isApprove ? 'For example: checked VAT number and totals against the PDF' : 'For example: duplicate of invoice #12'}
        />
        {showError && (
          <p id="decision-note-error" className="field__message field__message--stop">
            {isApprove ? 'Say what you checked before approving.' : 'Give a reason for rejecting.'}
          </p>
        )}

        <div className="dialog__actions">
          <button type="button" className="button button--quiet" onClick={onCancel} disabled={busy}>
            Cancel
          </button>
          <button type="submit" className={`button ${isApprove ? 'button--approve' : 'button--reject'}`} disabled={busy}>
            {busy ? 'Saving…' : isApprove ? 'Approve invoice' : 'Reject invoice'}
          </button>
        </div>
      </form>
    </dialog>
  );
}
