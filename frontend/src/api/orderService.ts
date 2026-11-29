import { httpRequest } from '@/api/http';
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

/** 对接订单服务真实接口：直接返回 PageResponse（无 ApiResponse 信封），其余字段 undefined 不传 */
export function pageOrders(query: OrderPageQuery): Promise<PageResponse<Order>> {
  return httpRequest<PageResponse<Order>>('/api/v1/admin/orders', {
    params: {
      page: query.page,
      size: query.size,
      orderNo: query.orderNo,
      merchantNo: query.merchantNo,
      status: query.status,
      payChannel: query.payChannel,
      subject: query.subject,
      channelOrderNo: query.channelOrderNo,
      createdAtFrom: query.createdAtFrom,
      createdAtTo: query.createdAtTo,
    },
    raw: true,
  });
}

export function getOrder(orderNo: string): Promise<Order> {
  return httpRequest<Order>(`/api/v1/orders/${orderNo}`);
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
