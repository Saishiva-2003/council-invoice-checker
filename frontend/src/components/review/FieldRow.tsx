import type { ReactNode } from 'react';
import type { Severity, ValidationIssue } from '../../api/types';
import type { Tone } from '../../lib/status';
import { worstSeverity } from '../../lib/status';
import { Mark } from '../Mark';

const TONE_FOR: Record<Severity, Tone> = { ERROR: 'stop', WARNING: 'warn', INFO: 'ok' };
const MARK_TITLE: Record<Tone | 'empty', string> = {
  ok: 'Checked',
  done: 'Checked',
  warn: 'Needs a look',
  stop: 'Problem',
  neutral: '',
  empty: 'Not found on the document',
};

interface FieldRowProps {
  id: string;
  label: string;
  issues: ValidationIssue[];
  /** Error from the form or the server for this input (e.g. "Enter a number"). */
  inputError?: string;
  isEmpty: boolean;
  children: ReactNode;
}

/**
 * One extracted field with its tick in the margin, like an auditor ticking a document.
 * Any problem the checks found for this field is written directly underneath.
 */
export function FieldRow({ id, label, issues, inputError, isEmpty, children }: FieldRowProps) {
  const worst = inputError ? 'ERROR' : worstSeverity(issues);
  const tone: Tone | 'empty' = worst ? TONE_FOR[worst] : isEmpty ? 'empty' : 'ok';
  const messageId = `${id}-messages`;
  const hasMessages = Boolean(inputError) || issues.length > 0;

  return (
    <div className={`field field--${tone}`}>
      <span className="field__margin">
        <Mark tone={tone} title={MARK_TITLE[tone]} />
      </span>
      <label htmlFor={id} className="field__label">
        {label}
      </label>
      <div className="field__control" aria-describedby={hasMessages ? messageId : undefined}>
        {children}
      </div>
      {hasMessages && (
        <ul id={messageId} className="field__messages">
          {inputError && <li className="field__message field__message--stop">{inputError}</li>}
          {issues.map((issue) => (
            <li
              key={issue.ruleCode + issue.message}
              className={`field__message field__message--${TONE_FOR[issue.severity]}`}
            >
              {issue.message}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
