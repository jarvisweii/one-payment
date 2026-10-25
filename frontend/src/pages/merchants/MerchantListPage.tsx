import { useCallback, useEffect, useState } from 'react';
import {
  App,
  Button,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Typography,
  Tooltip,
} from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { EyeInvisibleOutlined, EyeOutlined, RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { MerchantStatusTag } from '@/components/StatusTag';
import { pageMerchants, resetMerchantSecret, saveMerchant, toggleMerchantStatus } from '@/api/merchantService';
import { formatDateTime, formatFeeRate, formatYuan } from '@/utils/format';
import { MERCHANT_STATUS_MAP } from '@/utils/status';
import { useAuth } from '@/store/auth';
import type { Merchant, MerchantStatus } from '@/types/merchant';

const STATUS_OPTIONS = (Object.keys(MERCHANT_STATUS_MAP) as MerchantStatus[]).map((s) => ({
  value: s,
  label: MERCHANT_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  name?: string;
  appId?: string;
  status?: MerchantStatus;
}

interface EditFormValues {
  name: string;
  contactName: string;
  contactEmail: string;
  contactPhone: string;
  feeRatePercent: number;
  status: MerchantStatus;
}

export default function MerchantListPage() {
  const [filterForm] = Form.useForm<FilterFormValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const { message, modal } = App.useApp();
  const { user: currentUser } = useAuth();
  const isAdmin = currentUser?.role === 'ADMIN';

  const [data, setData] = useState<Merchant[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});
  const [editing, setEditing] = useState<Merchant | null>(null);
  const [creating, setCreating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [secretTarget, setSecretTarget] = useState<Merchant | null>(null);
  const [secretVisible, setSecretVisible] = useState(false);

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageMerchants({ page: p, size: s, ...f });
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载商户失败');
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

  const openEdit = (merchant: Merchant) => {
    editForm.setFieldsValue({
      name: merchant.name,
      contactName: merchant.contactName,
      contactEmail: merchant.contactEmail,
      contactPhone: merchant.contactPhone,
      feeRatePercent: Number((merchant.feeRate / 100).toFixed(2)),
      status: merchant.status,
    });
    setEditing(merchant);
  };

  const handleSave = async () => {
    const values = await editForm.validateFields();
    setSaving(true);
    try {
      await saveMerchant({
        id: editing?.id,
        name: values.name,
        contactName: values.contactName,
        contactEmail: values.contactEmail,
        contactPhone: values.contactPhone,
        feeRate: Math.round(values.feeRatePercent * 100),
        status: values.status,
      });
      message.success(editing ? '商户已更新' : '商户已创建');
      setEditing(null);
      setCreating(false);
      void load(page, size, filters);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = (merchant: Merchant) => {
    const disabling = merchant.status === 'ACTIVE';
    modal.confirm({
      title: disabling ? '停用商户' : '启用商户',
      content: `确认${disabling ? '停用' : '启用'}商户 ${merchant.name} 吗？停用后该商户无法发起新交易。`,
      okText: '确认',
      okButtonProps: disabling ? { danger: true } : undefined,
      cancelText: '取消',
      onOk: async () => {
        await toggleMerchantStatus(merchant.id);
        message.success(`商户已${disabling ? '停用' : '启用'}`);
        void load(page, size, filters);
      },
    });
  };

  const handleResetSecret = (merchant: Merchant) => {
    modal.confirm({
      title: '重置密钥',
      content: `确认重置商户 ${merchant.name}（${merchant.appId}）的 appSecret 吗？旧密钥立即失效，请同步更新商户侧配置。`,
      okText: '确认重置',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        const result = await resetMerchantSecret(merchant.id);
        message.success('密钥已重置，请及时通知商户');
        setSecretVisible(true);
        setSecretTarget({ ...merchant, appSecret: result.appSecret });
        void load(page, size, filters);
      },
    });
  };

  const copySecret = async (secret: string) => {
    await navigator.clipboard.writeText(secret);
    message.success('已复制到剪贴板');
  };

  const columns: ColumnsType<Merchant> = [
    { title: '商户名称', dataIndex: 'name', width: 150 },
    { title: 'AppId', dataIndex: 'appId', width: 160 },
    { title: '费率', dataIndex: 'feeRate', width: 100, render: (v: number) => formatFeeRate(v) },
    { title: '联系人', dataIndex: 'contactName', width: 100 },
    { title: '联系邮箱', dataIndex: 'contactEmail', ellipsis: true },
    { title: '余额', dataIndex: 'balanceFen', width: 130, render: (v: number) => formatYuan(v) },
    { title: '状态', dataIndex: 'status', width: 90, render: (s: MerchantStatus) => <MerchantStatusTag status={s} /> },
    { title: '创建时间', dataIndex: 'createdAt', width: 165, render: (v: string) => formatDateTime(v) },
    {
      title: '操作',
      key: 'action',
      width: 240,
      render: (_, record) => (
        <Space onClick={(e) => e.stopPropagation()}>
          <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
            <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => openEdit(record)}>
              编辑
            </Button>
          </Tooltip>
          <a onClick={() => { setSecretTarget(record); setSecretVisible(false); }}>查看密钥</a>
          <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
            <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => handleResetSecret(record)}>
              重置密钥
            </Button>
          </Tooltip>
          <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
            <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => handleToggle(record)}>
              {record.status === 'ACTIVE' ? '停用' : '启用'}
            </Button>
          </Tooltip>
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
      title="商户管理"
      subtitle="接入商户与费率管理"
      extra={
        <Tooltip title={isAdmin ? '' : '仅管理员可新增商户'}>
          <Button type="primary" disabled={!isAdmin} onClick={openCreate}>
            新增商户
          </Button>
        </Tooltip>
      }
    >
      <Form<FilterFormValues> form={filterForm} layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="name" label="名称">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 180 }} />
        </Form.Item>
        <Form.Item name="appId" label="AppId">
          <Input placeholder="app_ 开头" allowClear style={{ width: 180 }} />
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

      <Table<Merchant>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        scroll={{ x: 1250 }}
      />

      <Modal
        title={editing ? `编辑商户 - ${editing.name}` : '新增商户'}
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
          <Form.Item name="name" label="商户名称" rules={[{ required: true, message: '请输入商户名称' }]}>
            <Input placeholder="商户名称" />
          </Form.Item>
          <Form.Item name="contactName" label="联系人" rules={[{ required: true, message: '请输入联系人' }]}>
            <Input placeholder="联系人姓名" />
          </Form.Item>
          <Form.Item
            name="contactEmail"
            label="联系邮箱"
            rules={[
              { required: true, message: '请输入邮箱' },
              { type: 'email', message: '邮箱格式不正确' },
            ]}
          >
            <Input placeholder="name@merchant.com" />
          </Form.Item>
          <Form.Item name="contactPhone" label="联系电话" rules={[{ required: true, message: '请输入联系电话' }]}>
            <Input placeholder="13800000000" />
          </Form.Item>
          <Form.Item
            name="feeRatePercent"
            label="费率（%）"
            rules={[{ required: true, message: '请输入费率' }]}
            extra="按百分比填写，保留 2 位小数，如 0.6 表示 0.6%"
          >
            <InputNumber style={{ width: '100%' }} min={0} max={100} precision={2} placeholder="0.60" />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
            <Select options={STATUS_OPTIONS} />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={`密钥信息 - ${secretTarget?.name ?? ''}`}
        width={480}
        open={secretTarget !== null}
        onClose={() => setSecretTarget(null)}
        destroyOnClose
      >
        {secretTarget && (
          <>
            <Typography.Paragraph>
              <Typography.Text type="secondary">AppId</Typography.Text>
              <br />
              <Space>
                <Typography.Text code>{secretTarget.appId}</Typography.Text>
                <a onClick={() => void copySecret(secretTarget.appId)}>复制</a>
              </Space>
            </Typography.Paragraph>
            <Typography.Paragraph>
              <Typography.Text type="secondary">AppSecret</Typography.Text>
              <br />
              <Space>
                <Typography.Text code>
                  {secretVisible ? secretTarget.appSecret : '•'.repeat(Math.min(secretTarget.appSecret.length, 20))}
                </Typography.Text>
                <a onClick={() => setSecretVisible((v) => !v)} aria-label="切换密钥显示">
                  {secretVisible ? <EyeInvisibleOutlined /> : <EyeOutlined />}
                </a>
                {secretVisible && <a onClick={() => void copySecret(secretTarget.appSecret)}>复制</a>}
              </Space>
            </Typography.Paragraph>
            <Typography.Text type="warning">
              请妥善保管密钥，泄露请立即重置。重置后旧密钥立即失效。
            </Typography.Text>
          </>
        )}
      </Drawer>
    </PageContainer>
  );
}
