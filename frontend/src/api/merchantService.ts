import { request } from '@/api/client';
import type { PageResponse } from '@/types/common';
import type { Merchant, MerchantPageQuery, SaveMerchantParams, ResetAppSecretResult } from '@/types/merchant';

export function pageMerchants(query: MerchantPageQuery): Promise<PageResponse<Merchant>> {
  return request<PageResponse<Merchant>>('/api/merchants', { params: { ...query } });
}

export function saveMerchant(params: SaveMerchantParams): Promise<Merchant> {
  return request<Merchant>('/api/merchants', { method: 'POST', body: params });
}

export function toggleMerchantStatus(id: string): Promise<Merchant> {
  return request<Merchant>(`/api/merchants/${id}/toggle-status`, { method: 'POST', body: {} });
}

export function resetMerchantSecret(id: string): Promise<ResetAppSecretResult> {
  return request<ResetAppSecretResult>(`/api/merchants/${id}/reset-secret`, { method: 'POST', body: {} });
}
