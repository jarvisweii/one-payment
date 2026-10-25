export interface OperationLog {
  id: string;
  time: string;
  operator: string;
  module: string;
  action: string;
  target: string;
  detail: string;
  ip: string;
}

import type { PageRequest } from './common';

export interface LogPageQuery extends PageRequest {
  operator?: string;
  module?: string;
  timeFrom?: string;
  timeTo?: string;
}
