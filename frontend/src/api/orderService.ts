import { request } from '@/api/client';
import type { PageResponse } from '@/types/common';
import type {
  Order,
  OrderPageQuery,
  OrderStats,
  DailyTrendPoint,
  ChannelSharePoint,
  CloseOrderParams,
} from '@/types/order';
import type { Refund } from '@/types/refund';

export function pageOrders(query: OrderPageQuery): Promise<PageResponse<Order>> {
  return request<PageResponse<Order>>('/api/orders', { params: { ...query } });
}

export function getOrder(orderNo: string): Promise<Order> {
  return request<Order>(`/api/orders/${orderNo}`);
}

export function closeOrder(params: CloseOrderParams): Promise<Order> {
  return request<Order>(`/api/orders/${params.orderNo}/close`, {
    method: 'POST',
    body: params,
  });
}

export function listOrderRefunds(orderNo: string): Promise<Refund[]> {
  return request<Refund[]>(`/api/orders/${orderNo}/refunds`);
}

export function exportOrders(query: Omit<OrderPageQuery, 'page' | 'size'>): Promise<Order[]> {
  return request<Order[]>('/api/orders/export', { params: { ...query } });
}

export function getDashboardStats(): Promise<OrderStats> {
  return request<OrderStats>('/api/dashboard/stats');
}

export function getDashboardTrend(): Promise<DailyTrendPoint[]> {
  return request<DailyTrendPoint[]>('/api/dashboard/trend');
}

export function getChannelShare(): Promise<ChannelSharePoint[]> {
  return request<ChannelSharePoint[]>('/api/dashboard/channel-share');
}
