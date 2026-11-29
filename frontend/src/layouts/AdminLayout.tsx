import { useMemo, useState } from 'react';
import { Avatar, Breadcrumb, Dropdown, Layout, Menu, Space, Typography } from 'antd';
import {
  ApiOutlined,
  DashboardOutlined,
  FileTextOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  RollbackOutlined,
  SettingOutlined,
  ShopOutlined,
  ShoppingOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { routeConfigs } from '@/router/index';
import { useAuth } from '@/store/auth';

const { Header, Sider, Content } = Layout;

const MENU_ICONS: Record<string, React.ReactNode> = {
  '/': <DashboardOutlined />,
  '/orders': <ShoppingOutlined />,
  '/refunds': <RollbackOutlined />,
  '/users': <TeamOutlined />,
  '/customer-users': <UserOutlined />,
  '/merchants': <ShopOutlined />,
  '/channels': <ApiOutlined />,
  '/settings': <SettingOutlined />,
  '/logs': <FileTextOutlined />,
};

export default function AdminLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  const menuItems = useMemo(
    () =>
      routeConfigs
        .filter((r) => !r.hidden)
        .map((r) => ({ key: r.path, icon: MENU_ICONS[r.path], label: r.title })),
    [],
  );

  const currentTitle =
    routeConfigs.find((r) => r.path === location.pathname)?.title ??
    (location.pathname === '/' ? '工作台' : '页面');

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider collapsible collapsed={collapsed} trigger={null} theme="dark">
        <div style={{ height: 48, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <Typography.Title level={5} style={{ color: '#fff', margin: 0 }}>
            OnePay 管理端
          </Typography.Title>
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header
          style={{
            background: '#fff',
            padding: '0 16px',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
          }}
        >
          <Space size="middle">
            {collapsed ? (
              <MenuUnfoldOutlined onClick={() => setCollapsed(false)} style={{ fontSize: 18 }} />
            ) : (
              <MenuFoldOutlined onClick={() => setCollapsed(true)} style={{ fontSize: 18 }} />
            )}
            <Breadcrumb items={[{ title: '首页' }, { title: currentTitle }]} />
          </Space>
          <Dropdown
            menu={{
              items: [
                {
                  key: 'logout',
                  icon: <LogoutOutlined />,
                  label: '退出登录',
                  onClick: () => {
                    logout();
                    navigate('/login', { replace: true });
                  },
                },
              ],
            }}
          >
            <Space style={{ cursor: 'pointer' }}>
              <Avatar icon={<UserOutlined />} size="small" />
              <Typography.Text>{user?.name}</Typography.Text>
            </Space>
          </Dropdown>
        </Header>
        <Content style={{ margin: 16 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
