import type { PayChannel } from './order';

export interface ChannelConfig {
  appId?: string;
  mchId?: string;
  apiKey?: string;
}

export interface Channel {
  code: PayChannel;
  name: string;
  enabled: boolean;
  weight: number;
  config: ChannelConfig;
  updatedAt: string;
}

export interface UpdateChannelParams {
  code: PayChannel;
  enabled: boolean;
  weight: number;
  config: ChannelConfig;
}
