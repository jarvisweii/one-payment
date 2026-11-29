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

/**
 * 支付渠道（对齐后端 PayChannel 枚举数值码）：0-未知 1-微信 2-支付宝 3-银联
 * 注意：mock 层仍使用字符串渠道（WECHAT/ALIPAY/UNIONPAY/SANDBOX，见 CHANNEL_NAME_MAP）。
 */
export type PayChannel = 0 | 1 | 2 | 3;

/** 数值渠道 → 名称（真实后端） */
export const PAY_CHANNEL_MAP: Record<PayChannel, string> = {
  0: '未知',
  1: '微信支付',
  2: '支付宝',
  3: '银联',
};

/** mock 层仍在用的字符串渠道（沙箱联调），与真实后端数值渠道并存 */
export type MockPayChannel = 'WECHAT' | 'ALIPAY' | 'UNIONPAY' | 'SANDBOX';

/** 对齐后端 OrderQueryRespDTO；merchantName 后端不返回，列表展示兜底为 '-' */
export interface Order {
  orderNo: string;
  outTradeNo: string;
  merchantNo: number;
  merchantName?: string;
  payChannel: PayChannel;
  payType: number;
  status: number;
  statusDesc: string;
  amount: number;
  refundAmount: number;
  currency: string;
  subject: string;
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
  subject?: string;
  channelOrderNo?: string;
  merchantNo?: number;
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
  channel: MockPayChannel;
  channelName: string;
  amountYuan: number;
}
