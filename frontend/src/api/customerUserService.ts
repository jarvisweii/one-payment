import { httpRequest } from '@/api/http';
import type { PageResponse } from '@/types/common';
import type {
  CustomerSaveUserParams,
  CustomerUpdateUserParams,
  CustomerUser,
  CustomerUserPageQuery,
} from '@/types/customerUser';

const BASE = '/api/v1/admin/customer-users';

/** 对接用户服务真实接口：分页直接返回 PageResponse（无 ApiResponse 信封） */
export function pageCustomerUsers(query: CustomerUserPageQuery): Promise<PageResponse<CustomerUser>> {
  return httpRequest<PageResponse<CustomerUser>>(BASE, {
    params: {
      page: query.page,
      size: query.size,
      username: query.username,
      name: query.name,
      status: query.status,
      merchantNo: query.merchantNo,
    },
    raw: true,
  });
}

export function createCustomerUser(params: Omit<CustomerSaveUserParams, 'id'>): Promise<CustomerUser> {
  return httpRequest<CustomerUser>(BASE, { method: 'POST', body: params });
}

export function updateCustomerUser(id: number, params: CustomerUpdateUserParams): Promise<CustomerUser> {
  return httpRequest<CustomerUser>(`${BASE}/${id}`, { method: 'PUT', body: params });
}

/** 按 id 是否存在路由到新增/编辑，尽量减少页面改动 */
export async function saveCustomerUser(params: CustomerSaveUserParams): Promise<CustomerUser> {
  if (params.id) {
    const { id, username, ...rest } = params;
    void username;
    return updateCustomerUser(id, rest);
  }
  return createCustomerUser(params);
}

export function toggleCustomerUserStatus(id: number): Promise<CustomerUser> {
  return httpRequest<CustomerUser>(`${BASE}/${id}/toggle-status`, { method: 'POST', body: {} });
}
