import { httpRequest } from '@/api/http';
import type { PageResponse } from '@/types/common';
import type {
  AdminResetPasswordParams,
  AdminSaveUserParams,
  AdminUpdateUserParams,
  AdminUser,
  AdminUserPageQuery,
} from '@/types/adminUser';

const BASE = '/api/v1/admin/users';

/** 对接用户服务真实接口：分页直接返回 PageResponse（无 ApiResponse 信封） */
export function pageAdminUsers(query: AdminUserPageQuery): Promise<PageResponse<AdminUser>> {
  return httpRequest<PageResponse<AdminUser>>(BASE, {
    params: {
      page: query.page,
      size: query.size,
      username: query.username,
      name: query.name,
      role: query.role,
      status: query.status,
    },
    raw: true,
  });
}

export function createAdminUser(params: Omit<AdminSaveUserParams, 'id'>): Promise<AdminUser> {
  return httpRequest<AdminUser>(BASE, { method: 'POST', body: params });
}

export function updateAdminUser(id: number, params: AdminUpdateUserParams): Promise<AdminUser> {
  return httpRequest<AdminUser>(`${BASE}/${id}`, { method: 'PUT', body: params });
}

/** 按 id 是否存在路由到新增/编辑，尽量减少页面改动 */
export async function saveAdminUser(params: AdminSaveUserParams): Promise<AdminUser> {
  if (params.id) {
    const { id, username, role, password, ...rest } = params;
    void username;
    void role;
    void password;
    return updateAdminUser(id, rest);
  }
  return createAdminUser(params);
}

export function toggleAdminUserStatus(id: number): Promise<AdminUser> {
  return httpRequest<AdminUser>(`${BASE}/${id}/toggle-status`, { method: 'POST', body: {} });
}

export function resetAdminUserPassword(params: AdminResetPasswordParams): Promise<null> {
  return httpRequest<null>(`${BASE}/${params.id}/reset-password`, {
    method: 'POST',
    body: { newPassword: params.newPassword },
  });
}
