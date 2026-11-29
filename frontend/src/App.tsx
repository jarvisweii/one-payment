import { App as AntdApp, ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { Navigate, RouterProvider, createBrowserRouter, useRoutes } from 'react-router-dom';
import type { RouteObject } from 'react-router-dom';
import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
import { AuthProvider, useAuth } from '@/store/auth';
import LoginPage from '@/pages/login/LoginPage';
import DashboardPage from '@/pages/dashboard/DashboardPage';
import OrderListPage from '@/pages/orders/OrderListPage';
import RefundListPage from '@/pages/refunds/RefundListPage';
import UserListPage from '@/pages/users/UserListPage';
import CustomerUserListPage from '@/pages/users/CustomerUserListPage';
import MerchantListPage from '@/pages/merchants/MerchantListPage';
import ChannelListPage from '@/pages/channels/ChannelListPage';
import SystemSettingsPage from '@/pages/settings/SystemSettingsPage';
import OperationLogPage from '@/pages/logs/OperationLogPage';
import NotFoundPage from '@/pages/error/NotFoundPage';
import AdminLayout from '@/layouts/AdminLayout';
import { routeConfigs } from '@/router/index';
import { seedDb } from '@/api/mock/db';
import { registerMockHandlers } from '@/api/mock/handlers';

dayjs.locale('zh-cn');
seedDb();
registerMockHandlers();

const pageMap: Record<string, React.ReactNode> = {
  工作台: <DashboardPage />,
  订单管理: <OrderListPage />,
  退款管理: <RefundListPage />,
  用户管理: <UserListPage />,
  普通用户: <CustomerUserListPage />,
  商户管理: <MerchantListPage />,
  渠道管理: <ChannelListPage />,
  系统设置: <SystemSettingsPage />,
  操作日志: <OperationLogPage />,
};

function RequireAuth({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return children;
}

function LoginOnly({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (user) return <Navigate to="/" replace />;
  return children;
}

const childRoutes: RouteObject[] = routeConfigs.map((r) => ({
  path: r.path === '/' ? undefined : r.path.slice(1),
  index: r.path === '/',
  element: pageMap[r.title],
}));

const routes: RouteObject[] = [
  {
    path: '/login',
    element: (
      <LoginOnly>
        <LoginPage />
      </LoginOnly>
    ),
  },
  {
    path: '/',
    element: (
      <RequireAuth>
        <AdminLayout />
      </RequireAuth>
    ),
    children: [...childRoutes, { path: '*', element: <NotFoundPage /> }],
  },
];

function InnerApp() {
  return useRoutes(routes);
}

const router = createBrowserRouter([
  {
    path: '*',
    element: (
      <AuthProvider>
        <InnerApp />
      </AuthProvider>
    ),
  },
]);

export default function App() {
  return (
    <ConfigProvider locale={zhCN}>
      <AntdApp>
        <RouterProvider router={router} />
      </AntdApp>
    </ConfigProvider>
  );
}
