import { request } from '@/api/client';
import type { Channel, UpdateChannelParams } from '@/types/channel';

export function listChannels(): Promise<Channel[]> {
  return request<Channel[]>('/api/channels');
}

export function updateChannel(params: UpdateChannelParams): Promise<Channel> {
  return request<Channel>(`/api/channels/${params.code}`, { method: 'PUT', body: params });
}
