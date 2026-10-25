import { useCallback, useEffect, useState } from 'react';
import { App, Button, Form, Input, Modal, Select, Space, Table, Tag, Tooltip } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { UserStatusTag, UserRoleTag } from '@/components/StatusTag';
import { pageUsers, resetUserPassword, saveUser, toggleUserStatus } from '@/api/userService';
import { formatDateTime } from '@/utils/format';
import { USER_ROLE_MAP, USER_STATUS_MAP } from '@/utils/status';
import { useAuth } from '@/store/auth';
import type { User, UserRole, UserStatus } from '@/types/user';

const ROLE_OPTIONS = (Object.keys(USER_ROLE_MAP) as UserRole[]).map((r) => ({
  value: r,
  label: USER_ROLE_MAP[r].label,
}));

const STATUS_OPTIONS = (Object.keys(USER_STATUS_MAP) as UserStatus[]).map((s) => ({
  value: s,
  label: USER_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  username?: string;
  name?: string;
  role?: UserRole;
  status?: UserStatus;
}

interface EditFormValues {
  username?: string;
  name: string;
  role: UserRole;
  email: string;
  phone: string;
  status: UserStatus;
}

interface ResetPwdFormValues {
  newPassword: string;
}

export default function UserListPage() {
  const [filterForm] = Form.useForm<FilterFormValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const [resetForm] = Form.useForm<ResetPwdFormValues>();
  const { message, modal } = App.useApp();
  const { user: currentUser } = useAuth();
  const isAdmin = currentUser?.role === 'ADMIN';

  const [data, setData] = useState<User[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});
  const [editing, setEditing] = useState<User | null>(null);
  const [creating, setCreating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [resetTarget, setResetTarget] = useState<User | null>(null);
  const [resetting, setResetting] = useState(false);

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageUsers({ page: p, size: s, ...f });
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载用户失败');
      } finally {
        setLoading(false);
      }
    },
    [message],
  );

  useEffect(() => {
    void load(1, 10, {});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onSearch = () => {
    const values = filterForm.getFieldsValue();
    setFilters(values);
    void load(1, size, values);
  };

  const onReset = () => {
    filterForm.resetFields();
    setFilters({});
    void load(1, size, {});
  };

  const openCreate = () => {
    editForm.resetFields();
    setCreating(true);
  };

  const openEdit = (user: User) => {
    editForm.setFieldsValue({
      username: user.username,
      name: user.name,
      role: user.role,
      email: user.email,
      phone: user.phone,
      status: user.status,
    });
    setEditing(user);
  };

  const handleSave = async () => {
    const values = await editForm.validateFields();
    setSaving(true);
    try {
      await saveUser({
        id: editing?.id,
        username: values.username ?? editing?.username ?? '',
        name: values.name,
        role: values.role,
        email: values.email,
        phone: values.phone,
        status: values.status,
      });
      message.success(editing ? '用户已更新' : '用户已创建');
      setEditing(null);
      setCreating(false);
      void load(page, size, filters);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = (user: User) => {
    const disabling = user.status === 'ACTIVE';
    modal.confirm({
      title: disabling ? '停用用户' : '启用用户',
      content: `确认${disabling ? '停用' : '启用'}用户 ${user.username}（${user.name}）吗？`,
      okText: '确认',
      okButtonProps: disabling ? { danger: true } : undefined,
      cancelText: '取消',
      onOk: async () => {
        await toggleUserStatus(user.id);
        message.success(`用户已${disabling ? '停用' : '启用'}`);
        void load(page, size, filters);
      },
    });
  };

  const handleResetPwd = async () => {
    if (!resetTarget) return;
    const values = await resetForm.validateFields();
    setResetting(true);
    try {
      await resetUserPassword({ id: resetTarget.id, newPassword: values.newPassword });
      message.success(`已重置 ${resetTarget.username} 的密码`);
      setResetTarget(null);
      resetForm.resetFields();
    } catch (e) {
      message.error(e instanceof Error ? e.message : '重置失败');
    } finally {
      setResetting(false);
    }
  };

  const columns: ColumnsType<User> = [
    { title: '用户名', dataIndex: 'username', width: 120 },
    { title: '姓名', dataIndex: 'name', width: 120 },
    { title: '角色', dataIndex: 'role', width: 100, render: (r: UserRole) => <UserRoleTag role={r} /> },
    { title: '邮箱', dataIndex: 'email', ellipsis: true },
    { title: '手机号', dataIndex: 'phone', width: 130 },
    { title: '状态', dataIndex: 'status', width: 90, render: (s: UserStatus) => <UserStatusTag status={s} /> },
    { title: '创建时间', dataIndex: 'createdAt', width: 165, render: (v: string) => formatDateTime(v) },
    {
      title: '最近登录',
      dataIndex: 'lastLoginAt',
      width: 165,
      render: (v?: string) => (v ? formatDateTime(v) : '-'),
    },
    {
      title: '操作',
      key: 'action',
      width: 220,
      render: (_, record) => {
        const self = record.username === currentUser?.username;
        return (
          <Space onClick={(e) => e.stopPropagation()}>
            <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
              <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => openEdit(record)}>
                编辑
              </Button>
            </Tooltip>
            <Tooltip title={!isAdmin ? '仅管理员可操作' : self ? '不能停用自己' : ''}>
              <Button
                type="link"
                size="small"
                style={{ padding: 0 }}
                disabled={!isAdmin || self}
                onClick={() => handleToggle(record)}
              >
                {record.status === 'ACTIVE' ? '停用' : '启用'}
              </Button>
            </Tooltip>
            <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
              <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => { resetForm.resetFields(); setResetTarget(record); }}>
                重置密码
              </Button>
            </Tooltip>
          </Space>
        );
      },
    },
  ];

  const pagination: TablePaginationConfig = {
    current: page,
    pageSize: size,
    total,
    showSizeChanger: true,
    showTotal: (t) => `共 ${t} 条`,
    onChange: (p, s) => void load(p, s, filters),
  };

  const editOpen = creating || editing !== null;

  return (
    <PageContainer
      title="用户管理"
      subtitle="管理后台账号（软删除，无物理删除）"
      extra={
        <Tooltip title={isAdmin ? '' : '仅管理员可新增用户'}>
          <Button type="primary" disabled={!isAdmin} onClick={openCreate}>
            新增用户
          </Button>
        </Tooltip>
      }
    >
      <Form<FilterFormValues> form={filterForm} layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="username" label="用户名">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 160 }} />
        </Form.Item>
        <Form.Item name="name" label="姓名">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 140 }} />
        </Form.Item>
        <Form.Item name="role" label="角色">
          <Select placeholder="全部角色" options={ROLE_OPTIONS} allowClear style={{ width: 120 }} />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select placeholder="全部状态" options={STATUS_OPTIONS} allowClear style={{ width: 120 }} />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" icon={<SearchOutlined />} onClick={onSearch}>
              查询
            </Button>
            <Button icon={<RedoOutlined />} onClick={onReset}>
              重置
            </Button>
          </Space>
        </Form.Item>
      </Form>

      <Table<User>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        scroll={{ x: 1200 }}
      />

      <Modal
        title={editing ? `编辑用户 - ${editing.username}` : '新增用户'}
        open={editOpen}
        confirmLoading={saving}
        onOk={() => void handleSave()}
        onCancel={() => {
          setEditing(null);
          setCreating(false);
        }}
        okText="保存"
        cancelText="取消"
        destroyOnClose
      >
        <Form<EditFormValues> form={editForm} layout="vertical">
          <Form.Item
            name="username"
            label="用户名"
            rules={[{ required: true, message: '请输入用户名' }]}
            extra={editing ? '用户名不可修改' : undefined}
          >
            <Input placeholder="登录用户名" disabled={editing !== null} />
          </Form.Item>
          <Form.Item name="name" label="姓名" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input placeholder="真实姓名" />
          </Form.Item>
          <Form.Item name="role" label="角色" rules={[{ required: true, message: '请选择角色' }]}>
            <Select options={ROLE_OPTIONS} placeholder="选择角色" />
          </Form.Item>
          <Form.Item
            name="email"
            label="邮箱"
            rules={[
              { required: true, message: '请输入邮箱' },
              { type: 'email', message: '邮箱格式不正确' },
            ]}
          >
            <Input placeholder="name@onepay.cn" />
          </Form.Item>
          <Form.Item name="phone" label="手机号" rules={[{ required: true, message: '请输入手机号' }]}>
            <Input placeholder="13900000000" />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
            <Select options={STATUS_OPTIONS} />
          </Form.Item>
          <Form.Item>
            <Tag color="warning">提示：用户不支持物理删除，仅可停用</Tag>
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`重置密码 - ${resetTarget?.username ?? ''}`}
        open={resetTarget !== null}
        confirmLoading={resetting}
        onOk={() => void handleResetPwd()}
        onCancel={() => setResetTarget(null)}
        okText="确认重置"
        cancelText="取消"
        destroyOnClose
      >
        <Form<ResetPwdFormValues> form={resetForm} layout="vertical">
          <Form.Item
            name="newPassword"
            label="新密码"
            rules={[
              { required: true, message: '请输入新密码' },
              { min: 8, message: '密码长度不能少于 8 位' },
            ]}
          >
            <Input.Password placeholder="至少 8 位" autoComplete="new-password" />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}
