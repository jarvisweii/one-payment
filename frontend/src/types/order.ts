/** 对齐后端 OrderStatus.java：0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款 */
export const ORDER_STATUS_DESC: Record<number, string> = {
  0: '待支付',
  1: '支付中',
  2: '支付成功',
  3: '支付失败',
  4: '已关闭',
  5: '已全额退款',
  6: '已部分退款',
};

/** 支付方式：1-扫码 2-JSAPI 3-H5 */
export const PAY_TYPE_DESC: Record<number, string> = {
  1: '扫码',
  2: 'JSAPI',
  3: 'H5',
};

export type PayChannel = 'WECHAT' | 'ALIPAY' | 'UNIONPAY' | 'SANDBOX';

/** 对齐后端 OrderQueryRespDTO（查询响应）；merchantName 为列表展示的冗余字段（mock 层联查填充，后端响应不含） */
export interface Order {
  orderNo: string;
  outTradeNo: string;
  merchantId: number;
  merchantName: string;
  payChannel: PayChannel;
  payType: number;
  status: number;
  statusDesc: string;
  amount: number;
  refundAmount: number;
  currency: string;
  subject: string;
  clientIp: string;
  notifyUrl: string;
  channelOrderNo: string;
  errCode?: string;
  errMsg?: string;
  expireTime?: string;
  payTime?: string;
  closeTime?: string;
  createdAt: string;
  updatedAt: string;
}

import type { PageRequest } from './common';

export interface OrderPageQuery extends PageRequest {
  orderNo?: string;
  merchantId?: number;
  payChannel?: PayChannel;
  status?: number;
  createdAtFrom?: string;
  createdAtTo?: string;
}

export interface CloseOrderParams {
  orderNo: string;
  remark?: string;
}

export interface OrderStats {
  todayAmountFen: number;
  todayOrderCount: number;
  todaySuccessRate: number;
  todayRefundAmountFen: number;
}

export interface DailyTrendPoint {
  date: string;
  amountYuan: number;
  orderCount: number;
}

export interface ChannelSharePoint {
  channel: PayChannel;
  channelName: string;
  amountYuan: number;
}
