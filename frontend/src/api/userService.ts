import { request } from '@/api/client';
import type { PageResponse } from '@/types/common';
import type { User, UserPageQuery, SaveUserParams, ResetPasswordParams } from '@/types/user';

export function pageUsers(query: UserPageQuery): Promise<PageResponse<User>> {
  return request<PageResponse<User>>('/api/users', { params: { ...query } });
}

export function saveUser(params: SaveUserParams): Promise<User> {
  return request<User>('/api/users', { method: 'POST', body: params });
}

export function toggleUserStatus(id: string): Promise<User> {
  return request<User>(`/api/users/${id}/toggle-status`, { method: 'POST', body: {} });
}

export function resetUserPassword(params: ResetPasswordParams): Promise<null> {
  return request<null>(`/api/users/${params.id}/reset-password`, {
    method: 'POST',
    body: { newPassword: params.newPassword },
  });
}
