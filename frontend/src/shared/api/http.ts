/** Error body the backend returns for every failure. */
export interface ApiErrorBody {
  code: string;
  message: string;
  details: string[];
  timestamp: string;
}

/** Thrown for any non-2xx response, carrying the backend's stable error code. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly details: string[] = [],
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

const USER_KEY = 'rbt.user';

/** The name recorded in the audit trail until single sign-on exists. */
export function currentUser(): string {
  return localStorage.getItem(USER_KEY) ?? 'demo.user';
}

export function setCurrentUser(name: string): void {
  localStorage.setItem(USER_KEY, name.trim() || 'demo.user');
}

/**
 * Calls the API under /api and returns the parsed JSON body.
 *
 * @throws ApiError for non-2xx responses (with the backend's code when it sent one)
 */
export async function http<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('X-User', currentUser());
  if (init.body && !(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  const response = await fetch(`/api${path}`, {...init, headers});
  if (!response.ok) {
    throw await toApiError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as Partial<ApiErrorBody>;
    return new ApiError(
      response.status,
      body.code ?? 'HTTP_' + response.status,
      body.message ?? response.statusText,
      body.details ?? [],
    );
  } catch {
    return new ApiError(response.status, 'HTTP_' + response.status, response.statusText);
  }
}
