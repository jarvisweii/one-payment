/** 商户状态（对齐 MerchantStatus.java）：0-待审核 1-启用 2-禁用 3-审核拒绝 */
export type MerchantStatus = 0 | 1 | 2 | 3;

/** 密钥对类型：1-商户密钥对 2-平台密钥对 */
export type MerchantKeyType = 1 | 2;

export interface MerchantKeyPair {
  type: MerchantKeyType;
  typeDesc: string;
  publicKey: string;
  /** 详情接口永不返回私钥，仅标记是否存在 */
  hasPrivateKey: boolean;
  createdAt: string;
}

export interface Merchant {
  id: number;
  merchantNo: number;
  name: string;
  contact: string;
  phone: string;
  email?: string;
  /** 万分比整数，60 = 0.6% */
  feeRate: number;
  appId: string;
  status: MerchantStatus;
  statusDesc?: string;
  auditTime?: string;
  auditBy?: string;
  remark?: string;
  createdAt: string;
  updatedAt: string;
  /** 仅详情接口返回 */
  keyPairs?: MerchantKeyPair[];
}

import type { PageRequest } from './common';

export interface MerchantPageQuery extends PageRequest {
  name?: string;
  status?: MerchantStatus;
  createdAtFrom?: string;
  createdAtTo?: string;
}

export interface SaveMerchantParams {
  id?: number;
  name: string;
  contact: string;
  phone: string;
  email?: string;
  /** 万分比整数，0-10000 */
  feeRate: number;
  remark?: string;
}

export interface MerchantAuditParams {
  approved: boolean;
  remark?: string;
}
