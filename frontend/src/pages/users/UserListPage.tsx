import { useCallback, useEffect, useState } from 'react';
import { App, Button, Form, Input, Modal, Select, Space, Table, Tag, Tooltip } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { AdminUserStatusTag, AdminUserRoleTag } from '@/components/StatusTag';
import {
  pageAdminUsers,
  resetAdminUserPassword,
  saveAdminUser,
  toggleAdminUserStatus,
} from '@/api/adminUserService';
import { formatDateTime } from '@/utils/format';
import { ADMIN_USER_ROLE_MAP, ADMIN_USER_STATUS_MAP } from '@/utils/status';
import type { AdminUser, AdminUserRole, AdminUserStatus } from '@/types/adminUser';

const ROLE_OPTIONS = (Object.keys(ADMIN_USER_ROLE_MAP) as unknown as AdminUserRole[]).map((r) => ({
  value: r,
  label: ADMIN_USER_ROLE_MAP[r].label,
}));

const STATUS_OPTIONS = (Object.keys(ADMIN_USER_STATUS_MAP) as unknown as AdminUserStatus[]).map((s) => ({
  value: s,
  label: ADMIN_USER_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  username?: string;
  name?: string;
  role?: AdminUserRole;
  status?: AdminUserStatus;
}

interface CreateFormValues {
  username: string;
  name: string;
  role: AdminUserRole;
  email?: string;
  phone?: string;
  password: string;
}

interface EditFormValues {
  name: string;
  email?: string;
  phone?: string;
}

interface ResetPwdFormValues {
  newPassword: string;
}

export default function UserListPage() {
  const [filterForm] = Form.useForm<FilterFormValues>();
  const [createForm] = Form.useForm<CreateFormValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const [resetForm] = Form.useForm<ResetPwdFormValues>();
  const { message, modal } = App.useApp();

  const [data, setData] = useState<AdminUser[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});
  const [editing, setEditing] = useState<AdminUser | null>(null);
  const [creating, setCreating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [resetTarget, setResetTarget] = useState<AdminUser | null>(null);
  const [resetting, setResetting] = useState(false);

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageAdminUsers({ page: p, size: s, ...f });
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
    createForm.resetFields();
    setCreating(true);
  };

  const openEdit = (user: AdminUser) => {
    editForm.setFieldsValue({
      name: user.name,
      email: user.email,
      phone: user.phone,
    });
    setEditing(user);
  };

  const handleSave = async () => {
    if (creating) {
      const values = await createForm.validateFields();
      setSaving(true);
      try {
        await saveAdminUser({
          username: values.username,
          name: values.name,
          role: values.role,
          email: values.email,
          phone: values.phone,
          password: values.password,
        });
        message.success('用户已创建');
        setCreating(false);
        createForm.resetFields();
        void load(1, size, filters);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '保存失败');
      } finally {
        setSaving(false);
      }
      return;
    }
    if (!editing) return;
    const values = await editForm.validateFields();
    setSaving(true);
    try {
      await saveAdminUser({
        id: editing.id,
        username: editing.username,
        name: values.name,
        role: editing.role,
        email: values.email,
        phone: values.phone,
        password: '',
      });
      message.success('用户已更新');
      setEditing(null);
      void load(page, size, filters);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = (user: AdminUser) => {
    const disabling = user.status === 1;
    modal.confirm({
      title: disabling ? '停用用户' : '启用用户',
      content: `确认${disabling ? '停用' : '启用'}用户 ${user.username}（${user.name}）吗？`,
      okText: '确认',
      okButtonProps: disabling ? { danger: true } : undefined,
      cancelText: '取消',
      onOk: async () => {
        try {
          await toggleAdminUserStatus(user.id);
          message.success(`用户已${disabling ? '停用' : '启用'}`);
          void load(page, size, filters);
        } catch (e) {
          message.error(e instanceof Error ? e.message : '操作失败');
        }
      },
    });
  };

  const handleResetPwd = async () => {
    if (!resetTarget) return;
    const values = await resetForm.validateFields();
    setResetting(true);
    try {
      await resetAdminUserPassword({ id: resetTarget.id, newPassword: values.newPassword });
      message.success(`已重置 ${resetTarget.username} 的密码`);
      setResetTarget(null);
      resetForm.resetFields();
    } catch (e) {
      message.error(e instanceof Error ? e.message : '重置失败');
    } finally {
      setResetting(false);
    }
  };

  const columns: ColumnsType<AdminUser> = [
    { title: '用户名', dataIndex: 'username', width: 120 },
    { title: '姓名', dataIndex: 'name', width: 120 },
    {
      title: '角色',
      dataIndex: 'role',
      width: 100,
      render: (r: AdminUserRole, record) => <AdminUserRoleTag role={r} roleDesc={record.roleDesc} />,
    },
    { title: '邮箱', dataIndex: 'email', ellipsis: true },
    { title: '手机号', dataIndex: 'phone', width: 130 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (s: AdminUserStatus, record) => <AdminUserStatusTag status={s} statusDesc={record.statusDesc} />,
    },
    {
      title: '最近登录',
      dataIndex: 'lastLoginAt',
      width: 165,
      render: (v?: string) => (v ? formatDateTime(v) : '-'),
    },
    { title: '创建时间', dataIndex: 'createdAt', width: 165, render: (v: string) => formatDateTime(v) },
    {
      title: '操作',
      key: 'action',
      width: 220,
      render: (_, record) => {
        const isAdminProtected = record.username === 'admin';
        return (
          <Space onClick={(e) => e.stopPropagation()}>
            <Tooltip title="编辑用户基本信息">
              <Button type="link" size="small" style={{ padding: 0 }} onClick={() => openEdit(record)}>
                编辑
              </Button>
            </Tooltip>
            <Tooltip title="重置登录密码">
              <Button
                type="link"
                size="small"
                style={{ padding: 0 }}
                onClick={() => {
                  resetForm.resetFields();
                  setResetTarget(record);
                }}
              >
                重置密码
              </Button>
            </Tooltip>
            <Tooltip title={isAdminProtected ? '超级管理员不可禁用' : ''}>
              <Button
                type="link"
                size="small"
                style={{ padding: 0 }}
                disabled={isAdminProtected && record.status === 1}
                onClick={() => handleToggle(record)}
              >
                {record.status === 1 ? '停用' : '启用'}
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

  return (
    <PageContainer
      title="用户管理"
      subtitle="管理后台账号（软删除，无物理删除）"
      extra={
        <Button type="primary" onClick={openCreate}>
          新增用户
        </Button>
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

      <Table<AdminUser>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        scroll={{ x: 1200 }}
      />

      <Modal
        title="新增用户"
        open={creating}
        confirmLoading={saving}
        onOk={() => void handleSave()}
        onCancel={() => setCreating(false)}
        okText="保存"
        cancelText="取消"
        destroyOnClose
      >
        <Form<CreateFormValues> form={createForm} layout="vertical">
          <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]}>
            <Input placeholder="登录用户名" />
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
            rules={[{ type: 'email', message: '邮箱格式不正确' }]}
          >
            <Input placeholder="name@onepay.cn" />
          </Form.Item>
          <Form.Item name="phone" label="手机号">
            <Input placeholder="13900000000" />
          </Form.Item>
          <Form.Item
            name="password"
            label="初始密码"
            rules={[
              { required: true, message: '请输入初始密码' },
              { min: 6, message: '密码长度不能少于 6 位' },
            ]}
          >
            <Input.Password placeholder="至少 6 位" autoComplete="new-password" />
          </Form.Item>
          <Form.Item>
            <Tag color="warning">提示：用户不支持物理删除，仅可停用</Tag>
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`编辑用户 - ${editing?.username ?? ''}`}
        open={editing !== null}
        confirmLoading={saving}
        onOk={() => void handleSave()}
        onCancel={() => setEditing(null)}
        okText="保存"
        cancelText="取消"
        destroyOnClose
      >
        <Form<EditFormValues> form={editForm} layout="vertical">
          <Form.Item name="name" label="姓名" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input placeholder="真实姓名" />
          </Form.Item>
          <Form.Item name="email" label="邮箱" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
            <Input placeholder="name@onepay.cn" />
          </Form.Item>
          <Form.Item name="phone" label="手机号">
            <Input placeholder="13900000000" />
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
              { min: 6, message: '密码长度不能少于 6 位' },
            ]}
          >
            <Input.Password placeholder="至少 6 位" autoComplete="new-password" />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}
