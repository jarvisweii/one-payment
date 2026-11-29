import type { ApiResponse } from '@/types/common';

export interface HttpOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  params?: Record<string, string | number | boolean | undefined>;
  /**
   * 接口直接返回业务数据（不包 ApiResponse 信封）。
   * 目前仅 GET /api/v1/admin/orders 与 GET /api/v1/admin/merchants 两个分页接口如此。
   */
  raw?: boolean;
  /** 以纯文本读取响应体（如密钥下载接口 text/plain），不做 JSON 解析 */
  responseType?: 'json' | 'text';
}

const BASE_URL = ''; // 开发环境经 vite proxy 转发到后端服务

function buildUrl(path: string, params?: HttpOptions['params']): string {
  const qs = Object.entries(params ?? {})
    .filter(([, v]) => v !== undefined)
    .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
    .join('&');
  return `${BASE_URL}${path}${qs ? `?${qs}` : ''}`;
}

async function parseError(resp: Response): Promise<Error> {
  let message = `请求失败（HTTP ${resp.status}）`;
  try {
    const data = (await resp.json()) as Partial<ApiResponse<unknown>>;
    if (data?.message) message = data.message;
  } catch {
    // 非 JSON 响应体，保留默认提示
  }
  return new Error(message);
}

/**
 * 真实后端 HTTP 客户端。
 * - 默认解析 ApiResponse 信封：code !== 0 抛业务错误（HTTP 仍为 200）。
 * - raw: true 时直接返回响应体（PageResponse 分页接口）。
 * - responseType: 'text' 时返回纯文本（密钥下载）。
 */
export async function httpRequest<T>(path: string, opts: HttpOptions = {}): Promise<T> {
  let resp: Response;
  try {
    resp = await fetch(buildUrl(path, opts.params), {
      method: opts.method ?? 'GET',
      headers: opts.body !== undefined ? { 'Content-Type': 'application/json' } : undefined,
      body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
      credentials: 'omit',
    });
  } catch {
    throw new Error('网络异常，请检查后端服务是否可用');
  }

  if (!resp.ok) throw await parseError(resp);

  if (opts.responseType === 'text') return (await resp.text()) as T;

  const data: unknown = await resp.json();
  if (opts.raw) return data as T;

  const envelope = data as ApiResponse<T>;
  if (envelope.code !== 0) throw new Error(envelope.message || '请求失败');
  return envelope.data;
}
