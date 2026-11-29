import { useCallback, useEffect, useState } from 'react';
import {
  App,
  Button,
  DatePicker,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Typography,
  Tooltip,
} from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import type { Dayjs } from 'dayjs';
import PageContainer from '@/components/PageContainer';
import { MerchantStatusTag } from '@/components/StatusTag';
import {
  auditMerchant,
  downloadMerchantKey,
  getMerchant,
  pageMerchants,
  saveMerchant,
  toggleMerchantStatus,
} from '@/api/merchantService';
import { formatDateTime, formatFeeRate } from '@/utils/format';
import { MERCHANT_STATUS_MAP } from '@/utils/status';
import { useAuth } from '@/store/auth';
import type { Merchant, MerchantStatus } from '@/types/merchant';

const STATUS_OPTIONS = (Object.keys(MERCHANT_STATUS_MAP) as unknown as MerchantStatus[]).map((s) => ({
  value: s,
  label: MERCHANT_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  name?: string;
  status?: MerchantStatus;
  createdAtRange?: [Dayjs, Dayjs];
}

interface EditFormValues {
  name: string;
  contact: string;
  phone: string;
  email?: string;
  feeRatePercent: number;
  remark?: string;
}

interface AuditFormValues {
  remark?: string;
}

function formatRangeDateTime(day: Dayjs, endOfDay = false): string {
  const d = endOfDay ? day.endOf('day') : day.startOf('day');
  return d.format('YYYY-MM-DD HH:mm:ss');
}

export default function MerchantListPage() {
  const [filterForm] = Form.useForm<FilterFormValues>();
  const [editForm] = Form.useForm<EditFormValues>();
  const [auditForm] = Form.useForm<AuditFormValues>();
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
  const [auditTarget, setAuditTarget] = useState<Merchant | null>(null);
  const [detailTarget, setDetailTarget] = useState<Merchant | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageMerchants({
          page: p,
          size: s,
          name: f.name,
          status: f.status,
          createdAtFrom: f.createdAtRange ? formatRangeDateTime(f.createdAtRange[0]) : undefined,
          createdAtTo: f.createdAtRange ? formatRangeDateTime(f.createdAtRange[1], true) : undefined,
        });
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
      contact: merchant.contact,
      phone: merchant.phone,
      email: merchant.email,
      feeRatePercent: Number((merchant.feeRate / 100).toFixed(2)),
      remark: merchant.remark,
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
        contact: values.contact,
        phone: values.phone,
        email: values.email,
        feeRate: Math.round(values.feeRatePercent * 100),
        remark: values.remark,
      });
      const wasCreate = !editing;
      const name = values.name;
      if (wasCreate) {
        modal.success({
          title: '新增成功',
          content: `商户 ${name} 已创建，等待管理员审核。`,
          okText: '知道了',
          onOk: () => {
            setEditing(null);
            setCreating(false);
            void load(page, size, filters);
          },
        });
      } else {
        message.success('商户已更新');
        setEditing(null);
        setCreating(false);
        void load(page, size, filters);
      }
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleAudit = async (approved: boolean) => {
    if (!auditTarget) return;
    const values = await auditForm.validateFields();
    try {
      await auditMerchant(auditTarget.id, { approved, remark: values.remark });
      const targetName = auditTarget.name;
      if (approved) {
        modal.success({
          title: '审核通过',
          content: `商户 ${targetName} 已启用，商户密钥对与平台密钥对已生成，可在详情中下载。`,
          okText: '知道了',
          onOk: () => {
            setAuditTarget(null);
            void load(page, size, filters);
          },
        });
      } else {
        message.success('已拒绝该商户申请');
        setAuditTarget(null);
        void load(page, size, filters);
      }
    } catch (e) {
      message.error(e instanceof Error ? e.message : '审核失败');
    }
  };

  const handleToggle = (merchant: Merchant) => {
    const disabling = merchant.status === 1;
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

  const openDetail = async (merchant: Merchant) => {
    setDetailLoading(true);
    setDetailTarget(merchant);
    try {
      const detail = await getMerchant(merchant.id);
      setDetailTarget(detail);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '加载商户详情失败');
      setDetailTarget(null);
    } finally {
      setDetailLoading(false);
    }
  };

  const handleDownload = async (merchant: Merchant, type: 1 | 2, part: 'public' | 'private') => {
    try {
      await downloadMerchantKey(merchant, type, part);
      message.success('密钥文件已下载');
    } catch (e) {
      message.error(e instanceof Error ? e.message : '下载失败');
    }
  };

  const columns: ColumnsType<Merchant> = [
    { title: '商户编号', dataIndex: 'merchantNo', width: 190 },
    { title: '商户名称', dataIndex: 'name', width: 140 },
    { title: '联系人', dataIndex: 'contact', width: 90 },
    { title: '联系电话', dataIndex: 'phone', width: 120 },
    { title: 'AppId', dataIndex: 'appId', width: 150 },
    { title: '费率', dataIndex: 'feeRate', width: 90, render: (v: number) => formatFeeRate(v) },
    { title: '状态', dataIndex: 'status', width: 90, render: (s: MerchantStatus) => <MerchantStatusTag status={s} /> },
    {
      title: '审核时间',
      dataIndex: 'auditTime',
      width: 165,
      render: (v?: string) => (v ? formatDateTime(v) : '-'),
    },
    { title: '创建时间', dataIndex: 'createdAt', width: 165, render: (v: string) => formatDateTime(v) },
    {
      title: '操作',
      key: 'action',
      width: 260,
      render: (_, record) => (
        <Space onClick={(e) => e.stopPropagation()} size={4}>
          <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
            <Button type="link" size="small" style={{ padding: 0 }} disabled={!isAdmin} onClick={() => openEdit(record)}>
              编辑
            </Button>
          </Tooltip>
          {record.status === 0 && (
            <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
              <Button
                type="link"
                size="small"
                style={{ padding: 0 }}
                disabled={!isAdmin}
                onClick={() => {
                  auditForm.resetFields();
                  setAuditTarget(record);
                }}
              >
                审核
              </Button>
            </Tooltip>
          )}
          {(record.status === 1 || record.status === 2) && (
            <Tooltip title={isAdmin ? '' : '仅管理员可操作'}>
              <Button
                type="link"
                size="small"
                style={{ padding: 0 }}
                disabled={!isAdmin}
                onClick={() => handleToggle(record)}
              >
                {record.status === 1 ? '停用' : '启用'}
              </Button>
            </Tooltip>
          )}
          <a onClick={() => void openDetail(record)}>详情/密钥</a>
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
        <Form.Item name="status" label="状态">
          <Select placeholder="全部状态" options={STATUS_OPTIONS} allowClear style={{ width: 120 }} />
        </Form.Item>
        <Form.Item name="createdAtRange" label="创建时间">
          <DatePicker.RangePicker style={{ width: 250 }} />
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
        scroll={{ x: 1450 }}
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
          <Form.Item name="contact" label="联系人" rules={[{ required: true, message: '请输入联系人' }]}>
            <Input placeholder="联系人姓名" />
          </Form.Item>
          <Form.Item name="phone" label="联系电话" rules={[{ required: true, message: '请输入联系电话' }]}>
            <Input placeholder="13800000000" />
          </Form.Item>
          <Form.Item
            name="email"
            label="联系邮箱"
            rules={[{ type: 'email', message: '邮箱格式不正确' }]}
          >
            <Input placeholder="name@merchant.com" />
          </Form.Item>
          <Form.Item
            name="feeRatePercent"
            label="费率（%）"
            rules={[{ required: true, message: '请输入费率' }]}
            extra="按百分比填写，保留 2 位小数，如 0.6 表示 0.6%"
          >
            <InputNumber style={{ width: '100%' }} min={0} max={100} precision={2} placeholder="0.60" />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea placeholder="备注（可选）" rows={2} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`审核商户 - ${auditTarget?.name ?? ''}`}
        open={auditTarget !== null}
        okText="审核通过"
        cancelText="审核拒绝"
        okButtonProps={{ type: 'primary' }}
        onCancel={() => void handleAudit(false)}
        onOk={() => void handleAudit(true)}
        destroyOnClose
      >
        <Typography.Paragraph type="secondary">
          审核通过后将生成商户密钥对与平台密钥对；拒绝后该商户无法再次编辑提交。
        </Typography.Paragraph>
        <Form<AuditFormValues> form={auditForm} layout="vertical">
          <Form.Item name="remark" label="审核备注">
            <Input.TextArea placeholder="审核备注（可选）" rows={3} />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={`商户详情 - ${detailTarget?.name ?? ''}`}
        width={560}
        open={detailTarget !== null}
        onClose={() => setDetailTarget(null)}
        loading={detailLoading && detailTarget === null}
        destroyOnClose
      >
        {detailTarget && (
          <>
            <Typography.Paragraph>
              <Typography.Text type="secondary">商户编号</Typography.Text>
              <br />
              <Typography.Text code>{detailTarget.merchantNo}</Typography.Text>
            </Typography.Paragraph>
            <Typography.Paragraph>
              <Typography.Text type="secondary">AppId</Typography.Text>
              <br />
              <Typography.Text code>{detailTarget.appId}</Typography.Text>
            </Typography.Paragraph>
            <Typography.Paragraph>
              <Typography.Text type="secondary">费率</Typography.Text>
              <br />
              {formatFeeRate(detailTarget.feeRate)}
            </Typography.Paragraph>
            <Typography.Title level={5} style={{ marginTop: 24 }}>
              密钥对
            </Typography.Title>
            {(detailTarget.keyPairs ?? []).length === 0 && (
              <Typography.Text type="secondary">暂无密钥对（商户审核通过后自动生成）</Typography.Text>
            )}
            {(detailTarget.keyPairs ?? []).map((pair) => (
              <div key={pair.type} style={{ marginBottom: 16, padding: 12, background: '#fafafa', borderRadius: 6 }}>
                <Space style={{ marginBottom: 8 }}>
                  <Typography.Text strong>{pair.typeDesc}</Typography.Text>
                  <Typography.Text type="secondary">创建于 {formatDateTime(pair.createdAt)}</Typography.Text>
                </Space>
                <Typography.Paragraph code style={{ wordBreak: 'break-all', marginBottom: 8 }}>
                  {pair.publicKey}
                </Typography.Paragraph>
                <Space>
                  <Button size="small" onClick={() => void handleDownload(detailTarget, pair.type, 'public')}>
                    下载公钥
                  </Button>
                  {pair.hasPrivateKey ? (
                    <Popconfirm
                      title="确认下载私钥？"
                      description="私钥仅平台留存，请妥善保管下载的文件，泄露可能导致资金风险。"
                      okText="仍要下载"
                      okButtonProps={{ danger: true }}
                      cancelText="取消"
                      onConfirm={() => void handleDownload(detailTarget, pair.type, 'private')}
                    >
                      <Button size="small" danger>
                        下载私钥
                      </Button>
                    </Popconfirm>
                  ) : (
                    <Typography.Text type="secondary">无私钥</Typography.Text>
                  )}
                </Space>
              </div>
            ))}
          </>
        )}
      </Drawer>
    </PageContainer>
  );
}
