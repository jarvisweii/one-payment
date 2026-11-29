import type { PageRequest } from './common';

/** 管理端用户角色：1 管理员 2 运营（对齐 AdminUserRole.java） */
export type AdminUserRole = 1 | 2;

/** 管理端用户状态：0 禁用 1 启用（对齐 AdminUserStatus.java） */
export type AdminUserStatus = 0 | 1;

/** 对齐 AdminUserRespDTO */
export interface AdminUser {
  id: number;
  username: string;
  name: string;
  role: AdminUserRole;
  roleDesc: string;
  email: string;
  phone: string;
  status: AdminUserStatus;
  statusDesc: string;
  lastLoginAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface AdminUserPageQuery extends PageRequest {
  username?: string;
  name?: string;
  role?: AdminUserRole;
  status?: AdminUserStatus;
}

export interface AdminSaveUserParams {
  id?: number;
  username: string;
  name: string;
  role: AdminUserRole;
  email?: string;
  phone?: string;
  password: string;
}

export interface AdminUpdateUserParams {
  name: string;
  email?: string;
  phone?: string;
}

export interface AdminResetPasswordParams {
  id: number;
  newPassword: string;
}
