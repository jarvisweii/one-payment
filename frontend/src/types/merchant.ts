export type MerchantStatus = 'ACTIVE' | 'DISABLED';

export interface Merchant {
  id: string;
  name: string;
  appId: string;
  appSecret: string;
  contactName: string;
  contactEmail: string;
  contactPhone: string;
  /** 万分比整数，60 = 0.6% */
  feeRate: number;
  status: MerchantStatus;
  balanceFen: number;
  createdAt: string;
}

import type { PageRequest } from './common';

export interface MerchantPageQuery extends PageRequest {
  name?: string;
  appId?: string;
  status?: MerchantStatus;
}

export interface SaveMerchantParams {
  id?: string;
  name: string;
  contactName: string;
  contactEmail: string;
  contactPhone: string;
  feeRate: number;
  status: MerchantStatus;
}

export interface ResetAppSecretResult {
  appId: string;
  appSecret: string;
}
