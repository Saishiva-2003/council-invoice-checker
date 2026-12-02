import type { InvoiceStatus, Severity, ValidationIssue } from '../api/types';

/** Plain-language names: what a clerk would say, not the enum. */
export const STATUS_LABEL: Record<InvoiceStatus, string> = {
  UPLOADED: 'Processing',
  EXTRACTION_FAILED: "Couldn't read",
  READY_FOR_APPROVAL: 'Ready to approve',
  NEEDS_REVIEW: 'Needs a look',
  BLOCKED: 'Blocked',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
};

/** Visual tone used for the mark and colour. */
export type Tone = 'ok' | 'warn' | 'stop' | 'neutral' | 'done';

export const STATUS_TONE: Record<InvoiceStatus, Tone> = {
  UPLOADED: 'neutral',
  EXTRACTION_FAILED: 'warn',
  READY_FOR_APPROVAL: 'ok',
  NEEDS_REVIEW: 'warn',
  BLOCKED: 'stop',
  APPROVED: 'done',
  REJECTED: 'neutral',
};

export const FINAL_STATUSES: InvoiceStatus[] = ['APPROVED', 'REJECTED'];

const SEVERITY_RANK: Record<Severity, number> = { INFO: 0, WARNING: 1, ERROR: 2 };

/** Worst severity among the issues for one field (null = no issues). */
export function worstSeverity(issues: ValidationIssue[]): Severity | null {
  let worst: Severity | null = null;
  for (const issue of issues) {
    if (worst === null || SEVERITY_RANK[issue.severity] > SEVERITY_RANK[worst]) {
      worst = issue.severity;
    }
  }
  return worst;
}

export function issuesFor(issues: ValidationIssue[], fieldName: string): ValidationIssue[] {
  return issues.filter((i) => i.fieldName === fieldName);
}

export function countBySeverity(issues: ValidationIssue[], severity: Severity): number {
  return issues.filter((i) => i.severity === severity).length;
}

export function plural(n: number, word: string): string {
  return `${n} ${word}${n === 1 ? '' : 's'}`;
}
