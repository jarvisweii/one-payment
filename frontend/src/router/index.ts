export interface RouteConfig {
  path: string;
  title: string;
  icon?: string;
  hidden?: boolean;
}

/** 导航单一来源：AdminLayout 菜单与 App 路由注册均由此数组驱动（element 由 App.pageMap 提供） */
export const routeConfigs: RouteConfig[] = [
  { path: '/', title: '工作台' },
  { path: '/orders', title: '订单管理' },
  { path: '/refunds', title: '退款管理' },
  { path: '/users', title: '用户管理' },
  { path: '/customer-users', title: '普通用户' },
  { path: '/merchants', title: '商户管理' },
  { path: '/channels', title: '渠道管理' },
  { path: '/settings', title: '系统设置' },
  { path: '/logs', title: '操作日志' },
];
