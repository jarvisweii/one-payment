import type { ApiResponse } from '@/types/common';

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  params?: Record<string, string | number | boolean | undefined>;
}

export interface HandlerContext {
  body?: unknown;
  query: URLSearchParams;
  /** 路径参数，如 /api/orders/:id → { id: 'ORD...' } */
  pathParams: Record<string, string>;
}

interface MockHandler {
  method: 'GET' | 'POST' | 'PUT' | 'DELETE';
  path: string;
  handler: (ctx: HandlerContext) => ApiResponse<unknown>;
}

const handlers: MockHandler[] = [];

/** mock 路由注册（由 api/mock/handlers 在启动时调用） */
export function registerHandler(handler: MockHandler): void {
  handlers.push(handler);
}

export async function request<T>(path: string, opts: RequestOptions = {}): Promise<T> {
  await delay(250);
  const matched = matchHandler(path, opts.method ?? 'GET');
  if (!matched) {
    throw new Error(`未实现的 mock 接口: ${opts.method ?? 'GET'} ${path}`);
  }
  const envelope = matched.handler({ body: opts.body, query: buildQuery(opts), pathParams: matched.pathParams });
  if (envelope.code !== 0) {
    throw new Error(envelope.message);
  }
  return envelope.data as T;
}

function delay(ms: number): Promise<void> {
  const { promise, resolve } = Promise.withResolvers<void>();
  setTimeout(resolve, ms);
  return promise;
}

function buildQuery(opts: RequestOptions): URLSearchParams {
  return new URLSearchParams(
    Object.entries(opts.params ?? {}).reduce<Record<string, string>>((acc, [k, v]) => {
      if (v !== undefined) acc[k] = String(v);
      return acc;
    }, {}),
  );
}

function matchHandler(
  path: string,
  method: 'GET' | 'POST' | 'PUT' | 'DELETE',
): { handler: MockHandler['handler']; pathParams: Record<string, string> } | undefined {
  const pathParts = path.split('?')[0].split('/').filter(Boolean);
  for (const h of handlers) {
    if (h.method !== method) continue;
    const patternParts = h.path.split('/').filter(Boolean);
    if (patternParts.length !== pathParts.length) continue;
    const pathParams: Record<string, string> = {};
    let matched = true;
    patternParts.forEach((part, i) => {
      if (part.startsWith(':')) {
        pathParams[part.slice(1)] = decodeURIComponent(pathParts[i]);
      } else if (part !== pathParts[i]) {
        matched = false;
      }
    });
    if (matched) return { handler: h.handler, pathParams };
  }
  return undefined;
}

export function ok<T>(data: T, message = 'ok'): ApiResponse<T> {
  return { code: 0, data, message };
}

export function fail<T>(message: string): ApiResponse<T>;
export function fail<T>(code: number, message: string): ApiResponse<T>;
export function fail<T>(codeOrMessage: number | string, maybeMessage?: string): ApiResponse<T> {
  if (typeof codeOrMessage === 'number') {
    return { code: codeOrMessage, data: undefined as T, message: maybeMessage ?? 'error' };
  }
  return { code: 1, data: undefined as T, message: codeOrMessage };
}
