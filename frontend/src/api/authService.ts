import { request } from '@/api/client';
import type { LoginResult } from '@/types/auth';

export function login(username: string, password: string): Promise<LoginResult> {
  return request<LoginResult>('/api/auth/login', { method: 'POST', body: { username, password } });
}
