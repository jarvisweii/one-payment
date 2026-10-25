export type RefundStatus = 'APPLIED' | 'SUCCESS' | 'REJECTED';

export interface Refund {
  id: string;
  orderNo: string;
  amountFen: number;
  reason: string;
  status: RefundStatus;
  operator: string;
  createdAt: string;
  processedAt?: string;
}

import type { PageRequest } from './common';

export interface RefundPageQuery extends PageRequest {
  refundId?: string;
  orderNo?: string;
  status?: RefundStatus;
}

export interface CreateRefundParams {
  orderNo: string;
  amountFen: number;
  reason: string;
}
