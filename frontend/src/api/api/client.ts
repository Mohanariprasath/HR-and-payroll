const TOKEN_KEY = 'workpulse_token';

export interface ApiErrorPayload {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  details?: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export class ApiError extends Error {
  status: number;
  details?: Record<string, string> | string;

  constructor(message: string, status: number, details?: Record<string, string> | string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function parseResponse<T>(res: Response): Promise<T> {
  const rawText = await res.text();
  let parsed: unknown = undefined;

  if (rawText) {
    try {
      parsed = JSON.parse(rawText);
    } catch {
      parsed = rawText;
    }
  }

  if (!res.ok) {
    if (parsed && typeof parsed === 'object') {
      const payload = parsed as ApiErrorPayload;
      const baseMsg = payload.message || payload.error || `Request failed with status ${res.status}`;
      const fieldMsg =
        payload.fieldErrors && Object.keys(payload.fieldErrors).length > 0
          ? ' — ' +
            Object.entries(payload.fieldErrors)
              .map(([k, v]) => `${k}: ${v}`)
              .join(', ')
          : '';
      const detailMsg = !fieldMsg && payload.details ? ` (${payload.details})` : '';
      throw new ApiError(
        `${baseMsg}${fieldMsg}${detailMsg}`,
        payload.status ?? res.status,
        payload.fieldErrors ?? payload.details
      );
    }
    const fallback = typeof parsed === 'string' && parsed.trim() ? parsed : res.statusText || `HTTP ${res.status}`;
    throw new ApiError(fallback, res.status);
  }

  return parsed as T;
}

function buildHeaders(contentType?: string): HeadersInit {
  const headers: Record<string, string> = {};
  if (contentType) {
    headers['Content-Type'] = contentType;
  }
  const token = getStoredToken();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  return headers;
}

export async function apiGet<T>(path: string): Promise<T> {
  const res = await fetch(path, {
    method: 'GET',
    headers: buildHeaders(),
  });
  return parseResponse<T>(res);
}

export async function apiPost<T>(path: string, body?: unknown): Promise<T> {
  const res = await fetch(path, {
    method: 'POST',
    headers: buildHeaders(body !== undefined ? 'application/json' : undefined),
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  return parseResponse<T>(res);
}

export async function apiPostText<T>(path: string, text: string): Promise<T> {
  const res = await fetch(path, {
    method: 'POST',
    headers: buildHeaders('text/plain'),
    body: text,
  });
  return parseResponse<T>(res);
}

export async function apiPut<T>(path: string, body?: unknown): Promise<T> {
  const res = await fetch(path, {
    method: 'PUT',
    headers: buildHeaders(body !== undefined ? 'application/json' : undefined),
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  return parseResponse<T>(res);
}

export async function apiPatch<T>(path: string, body?: unknown): Promise<T> {
  const res = await fetch(path, {
    method: 'PATCH',
    headers: buildHeaders(body !== undefined ? 'application/json' : undefined),
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  return parseResponse<T>(res);
}

export async function apiDelete<T = void>(path: string): Promise<T> {
  const res = await fetch(path, {
    method: 'DELETE',
    headers: buildHeaders(),
  });
  return parseResponse<T>(res);
}
