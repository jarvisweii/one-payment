import { useCallback, useEffect, useState } from 'react';
import { App, Button, Form, Input, InputNumber, Modal, Select, Space, Table, Tooltip } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { CustomerUserStatusTag } from '@/components/StatusTag';
import { pageCustomerUsers, saveCustomerUser, toggleCustomerUserStatus } from '@/api/customerUserService';
import { formatDateTime } from '@/utils/format';
import { CUSTOMER_USER_STATUS_MAP } from '@/utils/status';
import type { CustomerUser, CustomerUserStatus } from '@/types/customerUser';

const STATUS_OPTIONS = (Object.keys(CUSTOMER_USER_STATUS_MAP) as unknown as CustomerUserStatus[]).map((s) => ({
  value: s,
  label: CUSTOMER_USER_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  username?: string;
  name?: string;
  status?: CustomerUserStatus;
  merchantNo?: number;
}

interface EditFormValues {
  username: string;
  name: string;
  phone?: string;
  email?: string;
  merchantNo?: number;
  remark?: string;
}

export default function CustomerUserListPage() {
  const [filterForm] = Form.useForm<FilterFormValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const { message, modal } = App.useApp();

  const [data, setData] = useState<CustomerUser[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});
  const [editing, setEditing] = useState<CustomerUser | null>(null);
  const [creating, setCreating] = useState(false);
  const [saving, setSaving] = useState(false);

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageCustomerUsers({ page: p, size: s, ...f });
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载普通用户失败');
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

  const openEdit = (user: CustomerUser) => {
    editForm.setFieldsValue({
      username: user.username,
      name: user.name,
      phone: user.phone,
      email: user.email,
      merchantNo: user.merchantNo,
      remark: user.remark,
    });
    setEditing(user);
  };

  const handleSave = async () => {
    const values = await editForm.validateFields();
    setSaving(true);
    try {
      await saveCustomerUser({
        id: editing?.id,
        username: values.username ?? editing?.username ?? '',
        name: values.name,
        phone: values.phone,
        email: values.email,
        merchantNo: values.merchantNo as number,
        remark: values.remark,
      });
      message.success(editing ? '普通用户已更新' : '普通用户已创建');
      setEditing(null);
      setCreating(false);
      void load(page, size, filters);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = (user: CustomerUser) => {
    const disabling = user.status === 1;
    modal.confirm({
      title: disabling ? '冻结用户' : '解冻用户',
      content: `确认${disabling ? '冻结' : '解冻'}用户 ${user.username}（${user.name}）吗？`,
      okText: '确认',
      okButtonProps: disabling ? { danger: true } : undefined,
      cancelText: '取消',
      onOk: async () => {
        try {
          await toggleCustomerUserStatus(user.id);
          message.success(`用户已${disabling ? '冻结' : '解冻'}`);
          void load(page, size, filters);
        } catch (e) {
          message.error(e instanceof Error ? e.message : '操作失败');
        }
      },
    });
  };

  const columns: ColumnsType<CustomerUser> = [
    { title: '用户编号', dataIndex: 'userNo', width: 100 },
    { title: '用户名', dataIndex: 'username', width: 120 },
    { title: '姓名', dataIndex: 'name', width: 110 },
    { title: '手机号', dataIndex: 'phone', width: 130 },
    { title: '邮箱', dataIndex: 'email', ellipsis: true },
    { title: '商户编号', dataIndex: 'merchantNo', width: 100 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (s: CustomerUserStatus, record) => <CustomerUserStatusTag status={s} statusDesc={record.statusDesc} />,
    },
    { title: '备注', dataIndex: 'remark', ellipsis: true },
    { title: '创建时间', dataIndex: 'createdAt', width: 165, render: (v: string) => formatDateTime(v) },
    {
      title: '操作',
      key: 'action',
      width: 140,
      render: (_, record) => (
        <Space onClick={(e) => e.stopPropagation()}>
          <Tooltip title="编辑用户信息">
            <Button type="link" size="small" style={{ padding: 0 }} onClick={() => openEdit(record)}>
              编辑
            </Button>
          </Tooltip>
          <Button type="link" size="small" style={{ padding: 0 }} onClick={() => handleToggle(record)}>
            {record.status === 1 ? '冻结' : '解冻'}
          </Button>
        </Space>
      ),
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
      title="普通用户"
      subtitle="管理商户侧普通用户账号（用户编号由平台生成）"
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
        <Form.Item name="status" label="状态">
          <Select placeholder="全部状态" options={STATUS_OPTIONS} allowClear style={{ width: 120 }} />
        </Form.Item>
        <Form.Item name="merchantNo" label="商户编号">
          <InputNumber placeholder="商户编号" min={1} style={{ width: 140 }} controls={false} />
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

      <Table<CustomerUser>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        scroll={{ x: 1300 }}
      />

      <Modal
        title={editing ? `编辑普通用户 - ${editing.username}` : '新增普通用户'}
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
          <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]} extra={editing ? '用户名不可修改' : undefined}>
            <Input placeholder="登录用户名" disabled={editing !== null} />
          </Form.Item>
          <Form.Item name="name" label="姓名" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input placeholder="真实姓名" />
          </Form.Item>
          <Form.Item name="phone" label="手机号">
            <Input placeholder="13900000000" />
          </Form.Item>
          <Form.Item name="email" label="邮箱" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
            <Input placeholder="name@example.com" />
          </Form.Item>
          <Form.Item
            name="merchantNo"
            label="所属商户编号"
            rules={[{ required: true, message: '请输入商户编号' }]}
            extra={editing ? '商户编号不可修改' : undefined}
          >
            <InputNumber min={1} style={{ width: '100%' }} controls={false} disabled={editing !== null} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} placeholder="备注信息" />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}
