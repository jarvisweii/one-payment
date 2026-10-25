import { useCallback, useEffect, useState } from 'react';
import { App, Button, Form, Input, Select, Space, Table, Tooltip } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { RefundStatusTag } from '@/components/StatusTag';
import OrderDetailDrawer from '@/pages/orders/OrderDetailDrawer';
import { approveRefund, pageRefunds, rejectRefund } from '@/api/refundService';
import { formatDateTime, formatYuan } from '@/utils/format';
import { REFUND_STATUS_MAP } from '@/utils/status';
import { useAuth } from '@/store/auth';
import type { Refund, RefundStatus } from '@/types/refund';

const STATUS_OPTIONS = (Object.keys(REFUND_STATUS_MAP) as RefundStatus[]).map((s) => ({
  value: s,
  label: REFUND_STATUS_MAP[s].label,
}));

interface FilterFormValues {
  refundId?: string;
  orderNo?: string;
  status?: RefundStatus;
}

export default function RefundListPage() {
  const [form] = Form.useForm<FilterFormValues>();
  const { message, modal } = App.useApp();
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [data, setData] = useState<Refund[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});
  const [detailOpen, setDetailOpen] = useState(false);
  const [detailOrderNo, setDetailOrderNo] = useState<string | undefined>();

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const result = await pageRefunds({ page: p, size: s, ...f });
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载退款单失败');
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
    const values = form.getFieldsValue();
    setFilters(values);
    void load(1, size, values);
  };

  const onReset = () => {
    form.resetFields();
    setFilters({});
    void load(1, size, {});
  };

  const handleApprove = (refund: Refund) => {
    modal.confirm({
      title: '审批退款',
      content: `确认通过退款单 ${refund.id}（金额 ${formatYuan(refund.amountFen)}）的审批吗？通过后立即退款并更新订单状态。`,
      okText: '审批通过',
      cancelText: '取消',
      onOk: async () => {
        await approveRefund(refund.id);
        message.success('退款审批通过，已更新订单');
        void load(page, size, filters);
      },
    });
  };

  const handleReject = (refund: Refund) => {
    modal.confirm({
      title: '驳回退款',
      content: `确认驳回退款单 ${refund.id} 的申请吗？`,
      okText: '确认驳回',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        await rejectRefund(refund.id);
        message.success('已驳回退款申请');
        void load(page, size, filters);
      },
    });
  };

  const columns: ColumnsType<Refund> = [
    { title: '退款单号', dataIndex: 'id', width: 140 },
    { title: '订单号', dataIndex: 'orderNo', width: 210 },
    { title: '退款金额', dataIndex: 'amountFen', width: 120, render: (v: number) => formatYuan(v) },
    { title: '退款原因', dataIndex: 'reason', ellipsis: true },
    { title: '状态', dataIndex: 'status', width: 100, render: (s: RefundStatus) => <RefundStatusTag status={s} /> },
    { title: '操作人', dataIndex: 'operator', width: 100 },
    { title: '申请时间', dataIndex: 'createdAt', width: 160, render: (v: string) => formatDateTime(v) },
    {
      title: '处理时间',
      dataIndex: 'processedAt',
      width: 160,
      render: (v?: string) => (v ? formatDateTime(v) : '-'),
    },
    {
      title: '操作',
      key: 'action',
      width: 180,
      render: (_, record) =>
        record.status === 'APPLIED' ? (
          <Space onClick={(e) => e.stopPropagation()}>
            <Tooltip title={isAdmin ? '' : '仅管理员可审批退款'}>
              <Button size="small" type="primary" disabled={!isAdmin} onClick={() => handleApprove(record)}>
                审批通过
              </Button>
            </Tooltip>
            <Tooltip title={isAdmin ? '' : '仅管理员可驳回退款'}>
              <Button size="small" danger disabled={!isAdmin} onClick={() => handleReject(record)}>
                驳回
              </Button>
            </Tooltip>
          </Space>
        ) : (
          '-'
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

  return (
    <PageContainer title="退款管理" subtitle="审批与追踪退款申请">
      <Form<FilterFormValues> form={form} layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="refundId" label="退款单号">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 180 }} />
        </Form.Item>
        <Form.Item name="orderNo" label="订单号">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 200 }} />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select placeholder="全部状态" options={STATUS_OPTIONS} allowClear style={{ width: 130 }} />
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

      <Table<Refund>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        onRow={(record) => ({
          onClick: () => {
            setDetailOrderNo(record.orderNo);
            setDetailOpen(true);
          },
          style: { cursor: 'pointer' },
        })}
        scroll={{ x: 1280 }}
      />

      <OrderDetailDrawer open={detailOpen} orderNo={detailOrderNo} onClose={() => setDetailOpen(false)} />
    </PageContainer>
  );
}
