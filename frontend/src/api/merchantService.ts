import { httpRequest } from '@/api/http';
import type { PageResponse } from '@/types/common';
import type {
  Merchant,
  MerchantAuditParams,
  MerchantKeyType,
  MerchantPageQuery,
  SaveMerchantParams,
} from '@/types/merchant';

const BASE = '/api/v1/admin/merchants';

/** 对接商户服务真实接口：分页直接返回 PageResponse（无 ApiResponse 信封） */
export function pageMerchants(query: MerchantPageQuery): Promise<PageResponse<Merchant>> {
  return httpRequest<PageResponse<Merchant>>(BASE, {
    params: {
      page: query.page,
      size: query.size,
      name: query.name,
      status: query.status,
      createdAtFrom: query.createdAtFrom,
      createdAtTo: query.createdAtTo,
    },
    raw: true,
  });
}

export function createMerchant(params: Omit<SaveMerchantParams, 'id'>): Promise<Merchant> {
  return httpRequest<Merchant>(BASE, { method: 'POST', body: params });
}

export function updateMerchant(id: number, params: Omit<SaveMerchantParams, 'id'>): Promise<Merchant> {
  return httpRequest<Merchant>(`${BASE}/${id}`, { method: 'PUT', body: params });
}

/** 按 id 是否存在路由到新增/编辑，尽量减少页面改动 */
export async function saveMerchant(params: SaveMerchantParams): Promise<Merchant> {
  if (params.id) {
    const { id, ...rest } = params;
    return updateMerchant(id, rest);
  }
  return createMerchant(params);
}

export function getMerchant(id: number): Promise<Merchant> {
  return httpRequest<Merchant>(`${BASE}/${id}`);
}

export function auditMerchant(id: number, params: MerchantAuditParams): Promise<Merchant> {
  return httpRequest<Merchant>(`${BASE}/${id}/audit`, { method: 'POST', body: params });
}

export function toggleMerchantStatus(id: number): Promise<Merchant> {
  return httpRequest<Merchant>(`${BASE}/${id}/toggle-status`, { method: 'POST', body: {} });
}

/** 请求密钥文本并触发浏览器下载；文件名由调用方传入的商户对象推导 */
export async function downloadMerchantKey(
  merchant: Merchant,
  type: MerchantKeyType,
  part: 'public' | 'private',
): Promise<void> {
  const content = await httpRequest<string>(`${BASE}/${merchant.id}/keys/${type}/download`, {
    params: { part },
    responseType: 'text',
  });
  const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${merchant.merchantNo}_${type}_${part}.txt`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
