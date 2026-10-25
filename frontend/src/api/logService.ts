import { request } from '@/api/client';
import type { PageResponse } from '@/types/common';
import type { LogPageQuery, OperationLog } from '@/types/log';

export function pageLogs(query: LogPageQuery): Promise<PageResponse<OperationLog>> {
  return request<PageResponse<OperationLog>>('/api/logs', { params: { ...query } });
}
