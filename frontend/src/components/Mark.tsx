import type { Tone } from '../lib/status';

// The auditor's tick mark. Each extracted field gets one in the margin.

interface MarkProps {
  tone: Tone | 'empty';
  title?: string;
  size?: number;
}

export function Mark({ tone, title, size = 18 }: MarkProps) {
  return (
    <svg
      className={`mark mark--${tone}`}
      width={size}
      height={size}
      viewBox="0 0 20 20"
      role={title ? 'img' : undefined}
      aria-label={title}
      aria-hidden={title ? undefined : true}
    >
      {tone === 'ok' || tone === 'done' ? (
        <path d="M4 10.5l4 4 8-9" fill="none" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" />
      ) : tone === 'warn' ? (
        <>
          <path d="M10 4v7.5" fill="none" strokeWidth="2.4" strokeLinecap="round" />
          <circle cx="10" cy="15.5" r="1.4" className="mark__dot" />
        </>
      ) : tone === 'stop' ? (
        <path d="M5 5l10 10M15 5L5 15" fill="none" strokeWidth="2.4" strokeLinecap="round" />
      ) : tone === 'neutral' ? (
        <circle cx="10" cy="10" r="4" fill="none" strokeWidth="2" />
      ) : (
        <path d="M6 10h8" fill="none" strokeWidth="2" strokeLinecap="round" />
      )}
    </svg>
  );
}
