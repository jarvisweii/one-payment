import { Tag } from 'antd';
import {
  ORDER_STATUS_MAP,
  REFUND_STATUS_MAP,
  USER_STATUS_MAP,
  MERCHANT_STATUS_MAP,
  USER_ROLE_MAP,
} from '@/utils/status';
import type { RefundStatus } from '@/types/refund';
import type { UserStatus, UserRole } from '@/types/user';
import type { MerchantStatus } from '@/types/merchant';

export function OrderStatusTag({ status, statusDesc }: { status: number; statusDesc?: string }) {
  const meta = ORDER_STATUS_MAP[status];
  return <Tag color={meta.color}>{statusDesc ?? meta.label}</Tag>;
}

export function RefundStatusTag({ status }: { status: RefundStatus }) {
  const meta = REFUND_STATUS_MAP[status];
  return <Tag color={meta.color}>{meta.label}</Tag>;
}

export function UserStatusTag({ status }: { status: UserStatus }) {
  const meta = USER_STATUS_MAP[status];
  return <Tag color={meta.color}>{meta.label}</Tag>;
}

export function MerchantStatusTag({ status }: { status: MerchantStatus }) {
  const meta = MERCHANT_STATUS_MAP[status];
  return <Tag color={meta.color}>{meta.label}</Tag>;
}

export function UserRoleTag({ role }: { role: UserRole }) {
  const meta = USER_ROLE_MAP[role];
  return <Tag color={meta.color}>{meta.label}</Tag>;
}
