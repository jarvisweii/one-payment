import type { PayChannel } from './order';

export interface SystemSettings {
  platformName: string;
  logoText: string;
  serviceEmail: string;
  defaultChannel: PayChannel;
  orderTimeoutMinutes: number;
  refundReview: boolean;
  loginMaxFailures: number;
  passwordMinLength: number;
  updatedAt: string;
}
