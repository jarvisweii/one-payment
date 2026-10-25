/** 对齐 pay-common ApiResponse<T>：code=0 成功，含时间戳（client 忽略） */
export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
  timestamp?: string;
}

/** 分页请求，对齐 pay-common PageRequest（page≥1，size 1-100） */
export interface PageRequest {
  page: number;
  size: number;
}

/** 对齐 pay-common PageResponse<T> */
export interface PageResponse<T> {
  list: T[];
  total: number;
  page: number;
  size: number;
  totalPage: number;
}
