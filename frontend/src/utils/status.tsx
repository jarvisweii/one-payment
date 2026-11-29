import { Tag } from 'antd';
import type { MockPayChannel } from '@/types/order';
import { ORDER_STATUS_DESC } from '@/types/order';
import type { RefundStatus } from '@/types/refund';
import type { UserStatus, UserRole } from '@/types/user';
import type { MerchantStatus } from '@/types/merchant';
import type { AdminUserStatus, AdminUserRole } from '@/types/adminUser';
import type { CustomerUserStatus } from '@/types/customerUser';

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

/** 商户状态 code → Tag 元数据（对齐 MerchantStatus.java 数值码） */
export const MERCHANT_STATUS_MAP: Record<MerchantStatus, StatusMeta> = {
  0: { label: '待审核', color: 'orange' },
  1: { label: '启用', color: 'green' },
  2: { label: '禁用', color: 'red' },
  3: { label: '审核拒绝', color: 'default' },
};

export const USER_ROLE_MAP: Record<UserRole, StatusMeta> = {
  ADMIN: { label: '管理员', color: 'geekblue' },
  OPERATOR: { label: '运营', color: 'cyan' },
};

/** 管理端用户状态 code → Tag 元数据（对齐 AdminUserStatus.java 数值码） */
export const ADMIN_USER_STATUS_MAP: Record<AdminUserStatus, StatusMeta> = {
  0: { label: '禁用', color: 'red' },
  1: { label: '启用', color: 'green' },
};

/** 管理端用户角色 code → Tag 元数据（对齐 AdminUserRole.java 数值码） */
export const ADMIN_USER_ROLE_MAP: Record<AdminUserRole, StatusMeta> = {
  1: { label: '管理员', color: 'geekblue' },
  2: { label: '运营', color: 'cyan' },
};

/** 普通用户状态 code → Tag 元数据（对齐 CustomerUserStatus.java 数值码） */
export const CUSTOMER_USER_STATUS_MAP: Record<CustomerUserStatus, StatusMeta> = {
  0: { label: '禁用', color: 'red' },
  1: { label: '启用', color: 'green' },
};

export const CHANNEL_NAME_MAP: Record<MockPayChannel, string> = {
  WECHAT: '微信支付',
  ALIPAY: '支付宝',
  UNIONPAY: '银联',
  SANDBOX: '沙箱通道',
};

export function renderStatusMeta(meta: StatusMeta) {
  return <Tag color={meta.color}>{meta.label}</Tag>;
}
