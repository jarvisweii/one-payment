import { Tag } from 'antd';
import type { PayChannel } from '@/types/order';
import { ORDER_STATUS_DESC } from '@/types/order';
import type { RefundStatus } from '@/types/refund';
import type { UserStatus, UserRole } from '@/types/user';
import type { MerchantStatus } from '@/types/merchant';

export interface StatusMeta {
  label: string;
  color: string;
}

/** 订单状态 code → Tag 元数据（对齐 OrderStatus.java 数值码） */
export const ORDER_STATUS_MAP: Record<number, StatusMeta> = {
  0: { label: ORDER_STATUS_DESC[0], color: 'orange' },
  1: { label: ORDER_STATUS_DESC[1], color: 'processing' },
  2: { label: ORDER_STATUS_DESC[2], color: 'green' },
  3: { label: ORDER_STATUS_DESC[3], color: 'red' },
  4: { label: ORDER_STATUS_DESC[4], color: 'default' },
  5: { label: ORDER_STATUS_DESC[5], color: 'magenta' },
  6: { label: ORDER_STATUS_DESC[6], color: 'purple' },
};

export const REFUND_STATUS_MAP: Record<RefundStatus, StatusMeta> = {
  APPLIED: { label: '待审批', color: 'orange' },
  SUCCESS: { label: '退款成功', color: 'green' },
  REJECTED: { label: '已驳回', color: 'red' },
};

export const USER_STATUS_MAP: Record<UserStatus, StatusMeta> = {
  ACTIVE: { label: '启用', color: 'green' },
  DISABLED: { label: '禁用', color: 'red' },
};

export const MERCHANT_STATUS_MAP: Record<MerchantStatus, StatusMeta> = {
  ACTIVE: { label: '启用', color: 'green' },
  DISABLED: { label: '停用', color: 'red' },
};

export const USER_ROLE_MAP: Record<UserRole, StatusMeta> = {
  ADMIN: { label: '管理员', color: 'geekblue' },
  OPERATOR: { label: '运营', color: 'cyan' },
};

export const CHANNEL_NAME_MAP: Record<PayChannel, string> = {
  WECHAT: '微信支付',
  ALIPAY: '支付宝',
  UNIONPAY: '银联',
  SANDBOX: '沙箱通道',
};

export function renderStatusMeta(meta: StatusMeta) {
  return <Tag color={meta.color}>{meta.label}</Tag>;
}
