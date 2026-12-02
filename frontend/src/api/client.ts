// Small fetch wrapper. Every error from the API (Spring ProblemDetail JSON)
// becomes an ApiError with a readable title, detail and per-field errors.

const BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, '');

export class ApiError extends Error {
  readonly status: number;
  readonly title: string;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, title: string, detail: string, fieldErrors: Record<string, string> = {}) {
    super(detail);
    this.status = status;
    this.title = title;
    this.fieldErrors = fieldErrors;
  }

  /** Someone else changed the invoice (optimistic locking). */
  get isConflict(): boolean {
    return this.status === 409 && this.title.toLowerCase().includes('changed by someone else');
  }
}

interface ProblemDetail {
  title?: string;
  detail?: string;
  errors?: Record<string, string>;
}

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(BASE_URL + path, init);
  } catch {
    throw new ApiError(
      0,
      "Can't reach the server",
      `No response from ${BASE_URL || 'the backend'}. Check that the backend is running on port 8080.`,
    );
  }

  if (!response.ok) {
    let problem: ProblemDetail = {};
    try {
      problem = (await response.json()) as ProblemDetail;
    } catch {
      // not JSON (e.g. a proxy error page); fall back to the status text
    }
    throw new ApiError(
      response.status,
      problem.title ?? `Request failed (${response.status})`,
      problem.detail ?? response.statusText ?? 'Something went wrong.',
      problem.errors ?? {},
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function jsonBody(body: unknown): RequestInit {
  return {
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  };
}

export function apiUrl(path: string): string {
  return BASE_URL + path;
}
