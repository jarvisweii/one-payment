import type { PageRequest } from './common';

/** 普通用户状态：0 禁用 1 启用（对齐 CustomerUserStatus.java） */
export type CustomerUserStatus = 0 | 1;

/** 对齐 CustomerUserRespDTO */
export interface CustomerUser {
  id: number;
  /** 平台生成的用户编号 */
  userNo: number;
  username: string;
  name: string;
  phone: string;
  email: string;
  status: CustomerUserStatus;
  statusDesc: string;
  merchantNo: number;
  remark: string;
  createdAt: string;
  updatedAt: string;
}

export interface CustomerUserPageQuery extends PageRequest {
  username?: string;
  name?: string;
  status?: CustomerUserStatus;
  merchantNo?: number;
}

export interface CustomerSaveUserParams {
  id?: number;
  username: string;
  name: string;
  phone?: string;
  email?: string;
  merchantNo: number;
  remark?: string;
}

export interface CustomerUpdateUserParams {
  name: string;
  phone?: string;
  email?: string;
  remark?: string;
}
