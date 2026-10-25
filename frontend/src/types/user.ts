export type UserStatus = 'ACTIVE' | 'DISABLED';
export type UserRole = 'ADMIN' | 'OPERATOR';

export interface User {
  id: string;
  username: string;
  name: string;
  role: UserRole;
  email: string;
  phone: string;
  status: UserStatus;
  createdAt: string;
  lastLoginAt?: string;
}

import type { PageRequest } from './common';

export interface UserPageQuery extends PageRequest {
  username?: string;
  name?: string;
  role?: UserRole;
  status?: UserStatus;
}

export interface SaveUserParams {
  id?: string;
  username: string;
  name: string;
  role: UserRole;
  email: string;
  phone: string;
  status: UserStatus;
}

export interface ResetPasswordParams {
  id: string;
  newPassword: string;
}
