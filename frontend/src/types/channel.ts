import type { MockPayChannel } from './order';

export interface ChannelConfig {
  appId?: string;
  mchId?: string;
  apiKey?: string;
}

export interface Channel {
  code: MockPayChannel;
  name: string;
  enabled: boolean;
  weight: number;
  config: ChannelConfig;
  updatedAt: string;
}

export interface UpdateChannelParams {
  code: MockPayChannel;
  enabled: boolean;
  weight: number;
  config: ChannelConfig;
}
