const BASE = import.meta.env.VITE_API_BASE || '/api';

export interface ApiEnvelope<T> {
  ok: boolean;
  message: string;
  data: T;
  requestId?: string;
}

export class ApiError extends Error {
  status: number;
  requestId?: string;

  constructor(message: string, status: number, requestId?: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.requestId = requestId;
  }
}

interface ApiRequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown;
  studentToken?: string | null;
  adminToken?: string | null;
  idempotencyKey?: string;
  timeoutMs?: number;
}

async function parseJson<T>(response: Response): Promise<ApiEnvelope<T>> {
  try {
    return await response.json();
  } catch {
    throw new ApiError('服务器响应格式错误', response.status);
  }
}

export async function apiRequest<T>(path: string, options: ApiRequestOptions = {}): Promise<T> {
  const { body, headers, studentToken, adminToken, idempotencyKey, timeoutMs = 15000, signal, ...rest } = options;
  const controller = signal ? null : new AbortController();
  const timeout = controller ? window.setTimeout(() => controller.abort(), timeoutMs) : null;

  let response: Response;
  try {
    response = await fetch(`${BASE}${path}`, {
      ...rest,
      signal: signal || controller?.signal,
      headers: {
        'Content-Type': 'application/json',
        ...(studentToken ? { 'X-Student-Token': studentToken } : {}),
        ...(adminToken ? { 'X-Admin-Token': adminToken } : {}),
        ...(idempotencyKey ? { 'X-Idempotency-Key': idempotencyKey } : {}),
        ...(headers || {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch (err) {
    const aborted = err instanceof DOMException && err.name === 'AbortError';
    throw new ApiError(aborted ? '请求超时，请稍后重试' : '无法连接到服务，请确认后端服务已启动', 0);
  } finally {
    if (timeout) {
      window.clearTimeout(timeout);
    }
  }

  const payload = await parseJson<T>(response);
  if (!response.ok || !payload.ok) {
    throw new ApiError(payload.message || '请求失败', response.status, payload.requestId);
  }
  return payload.data;
}

export const api = {
  get: <T>(path: string, options?: ApiRequestOptions) =>
    apiRequest<T>(path, { ...options, method: 'GET' }),
  post: <T>(path: string, body?: unknown, options?: ApiRequestOptions) =>
    apiRequest<T>(path, { ...options, method: 'POST', body }),
};

export { BASE as API_BASE };
