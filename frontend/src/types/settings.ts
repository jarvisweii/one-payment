import type { MockPayChannel } from './order';

export interface SystemSettings {
  platformName: string;
  logoText: string;
  serviceEmail: string;
  defaultChannel: MockPayChannel;
  orderTimeoutMinutes: number;
  refundReview: boolean;
  loginMaxFailures: number;
  passwordMinLength: number;
  updatedAt: string;
}
