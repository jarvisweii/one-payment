import { request } from '@/api/client';
import type { PageResponse } from '@/types/common';
import type { Refund, RefundPageQuery, CreateRefundParams } from '@/types/refund';

export function pageRefunds(query: RefundPageQuery): Promise<PageResponse<Refund>> {
  return request<PageResponse<Refund>>('/api/refunds', { params: { ...query } });
}

export function createRefund(params: CreateRefundParams): Promise<Refund> {
  return request<Refund>('/api/refunds', { method: 'POST', body: params });
}

export function approveRefund(refundId: string): Promise<Refund> {
  return request<Refund>(`/api/refunds/${refundId}/approve`, { method: 'POST', body: {} });
}

export function rejectRefund(refundId: string): Promise<Refund> {
  return request<Refund>(`/api/refunds/${refundId}/reject`, { method: 'POST', body: {} });
}
