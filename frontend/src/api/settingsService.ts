import { request } from '@/api/client';
import type { SystemSettings } from '@/types/settings';

export function getSettings(): Promise<SystemSettings> {
  return request<SystemSettings>('/api/settings');
}

export function updateSettings(settings: SystemSettings): Promise<SystemSettings> {
  return request<SystemSettings>('/api/settings', { method: 'PUT', body: settings });
}
