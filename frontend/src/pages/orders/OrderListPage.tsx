import { useCallback, useEffect, useState } from 'react';
import { App, Button, DatePicker, Form, Input, InputNumber, Modal, Select, Space, Table } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import dayjs from 'dayjs';
import { DownloadOutlined, RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { OrderStatusTag } from '@/components/StatusTag';
import OrderDetailDrawer from './OrderDetailDrawer';
import { closeOrder, exportOrders, pageOrders } from '@/api/orderService';
import { createRefund } from '@/api/refundService';
import { formatYuan, yuanToFen } from '@/utils/format';

import { ORDER_STATUS_DESC, PAY_CHANNEL_MAP } from '@/types/order';
import type { Order, OrderPageQuery, PayChannel } from '@/types/order';

const STATUS_OPTIONS = Object.keys(ORDER_STATUS_DESC).map((code) => ({
  value: Number(code),
  label: ORDER_STATUS_DESC[Number(code)],
}));

const CHANNEL_OPTIONS = (Object.keys(PAY_CHANNEL_MAP) as unknown as PayChannel[]).map((c) => ({
  value: c,
  label: PAY_CHANNEL_MAP[c],
}));

interface FilterFormValues {
  orderNo?: string;
  merchantNo?: string;
  payChannel?: PayChannel;
  status?: number;
  createdAt?: [dayjs.Dayjs, dayjs.Dayjs];
}

interface RefundFormValues {
  amountYuan: number;
  reason: string;
}

type ListQuery = Omit<OrderPageQuery, 'page' | 'size'>;

export default function OrderListPage() {
  const [form] = Form.useForm<FilterFormValues>();
  const [refundForm] = Form.useForm<RefundFormValues>();
  const { message, modal } = App.useApp();

  const [data, setData] = useState<Order[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [detailOrderNo, setDetailOrderNo] = useState<string | undefined>();
  const [detailOpen, setDetailOpen] = useState(false);
  const [refundOrder, setRefundOrder] = useState<Order | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [filters, setFilters] = useState<ListQuery>({});

  const toQuery = (values: FilterFormValues): ListQuery => ({
    orderNo: values.orderNo,
    merchantNo: values.merchantNo ? Number(values.merchantNo) : undefined,
    payChannel: values.payChannel,
    status: values.status,
    createdAtFrom: values.createdAt?.[0]?.startOf('day').format('YYYY-MM-DD HH:mm:ss'),
    createdAtTo: values.createdAt?.[1]?.endOf('day').format('YYYY-MM-DD HH:mm:ss'),
  });

  const load = useCallback(
    async (p: number, s: number, f: ListQuery) => {
      setLoading(true);
      try {
        const result = await pageOrders({ page: p, size: s, ...f });
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载订单失败');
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
    const q = toQuery(form.getFieldsValue());
    setFilters(q);
    void load(1, size, q);
  };

  const onReset = () => {
    form.resetFields();
    setFilters({});
    void load(1, size, {});
  };

  const handleExport = async () => {
    const rows = await exportOrders(filters);
    const header = ['订单号', '商户业务单号', '商品标题', '商户编号', '渠道', '金额(分)', '已退款(分)', '状态', '创建时间'];
    const body = rows.map((o) =>
      [
        o.orderNo,
        o.outTradeNo,
        o.subject,
        o.merchantNo,
        o.payChannel,
        o.amount,
        o.refundAmount,
        ORDER_STATUS_DESC[o.status],
        o.createdAt,
      ]
        .map((cell) => `"${String(cell).replace(/"/g, '""')}"`)
        .join(','),
    );
    const csv = `\ufeff${[header.join(','), ...body].join('\n')}`;
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `orders_${dayjs().format('YYYYMMDDHHmmss')}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    message.success(`已导出 ${rows.length} 条订单`);
  };

  const handleCloseOrder = (order: Order) => {
    modal.confirm({
      title: '关闭订单',
      content: `确认关闭订单 ${order.orderNo} 吗？关闭后不可恢复。`,
      okText: '确认关闭',
      cancelText: '取消',
      onOk: async () => {
        await closeOrder({ orderNo: order.orderNo });
        message.success('订单已关闭');
        void load(page, size, filters);
      },
    });
  };

  const handleRefundSubmit = async () => {
    if (!refundOrder) return;
    const values = await refundForm.validateFields();
    setSubmitting(true);
    try {
      const refund = await createRefund({
        orderNo: refundOrder.orderNo,
        amountFen: yuanToFen(values.amountYuan),
        reason: values.reason,
      });
      message.success(refund.status === 'APPLIED' ? '退款申请已提交，等待审批' : '退款成功');
      setRefundOrder(null);
      void load(page, size, filters);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '退款失败');
    } finally {
      setSubmitting(false);
    }
  };

  const columns: ColumnsType<Order> = [
    { title: '订单号', dataIndex: 'orderNo', width: 190 },
    { title: '商品标题', dataIndex: 'subject', ellipsis: true },
    { title: '商户', dataIndex: 'merchantName', width: 130, render: (v?: string) => v ?? '-' },
    { title: '渠道', dataIndex: 'payChannel', width: 90, render: (c: PayChannel) => PAY_CHANNEL_MAP[c] ?? '-' },
    { title: '金额', dataIndex: 'amount', width: 110, render: (v: number) => formatYuan(v) },
    { title: '已退款', dataIndex: 'refundAmount', width: 110, render: (v: number) => formatYuan(v) },
    {
      title: '状态',
      dataIndex: 'status',
      width: 110,
      render: (s: number, record) => <OrderStatusTag status={s} statusDesc={record.statusDesc} />,
    },
    {
      title: '创建时间',
      dataIndex: 'createdAt',
      width: 165,
      render: (v: string) => v.slice(0, 19).replace('T', ' '),
    },
    {
      title: '操作',
      key: 'action',
      width: 190,
      render: (_, record) => (
        <Space onClick={(e) => e.stopPropagation()}>
          <a onClick={() => { setDetailOrderNo(record.orderNo); setDetailOpen(true); }}>详情</a>
          {(record.status === 0 || record.status === 1) && (
            <a onClick={() => handleCloseOrder(record)}>关闭订单</a>
          )}
          {canRefund(record) && (
            <a onClick={() => { refundForm.resetFields(); setRefundOrder(record); }}>发起退款</a>
          )}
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

  const refundableFen = refundOrder ? refundOrder.amount - refundOrder.refundAmount : 0;

  return (
    <PageContainer
      title="订单管理"
      subtitle="查询与处理平台支付订单"
      extra={
        <Button icon={<DownloadOutlined />} onClick={() => void handleExport()}>
          导出 CSV
        </Button>
      }
    >
      <Form<FilterFormValues> form={form} layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="orderNo" label="订单号">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 200 }} />
        </Form.Item>
        <Form.Item name="merchantNo" label="商户编号">
          <Input placeholder="商户编号" allowClear style={{ width: 120 }} />
        </Form.Item>
        <Form.Item name="payChannel" label="渠道">
          <Select placeholder="全部渠道" options={CHANNEL_OPTIONS} allowClear style={{ width: 130 }} />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select placeholder="全部状态" options={STATUS_OPTIONS} allowClear style={{ width: 130 }} />
        </Form.Item>
        <Form.Item name="createdAt" label="创建时间">
          <DatePicker.RangePicker showTime />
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

      <Table<Order>
        rowKey="orderNo"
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
        scroll={{ x: 1200 }}
      />

      <OrderDetailDrawer open={detailOpen} orderNo={detailOrderNo} onClose={() => setDetailOpen(false)} />

      <Modal
        title={`发起退款 - ${refundOrder?.orderNo ?? ''}`}
        open={refundOrder !== null}
        confirmLoading={submitting}
        onOk={() => void handleRefundSubmit()}
        onCancel={() => setRefundOrder(null)}
        okText="提交退款"
        cancelText="取消"
        destroyOnClose
      >
        {refundOrder && (
          <>
            <p>
              可退金额：{formatYuan(refundableFen)}（订单金额 {formatYuan(refundOrder.amount)}）
            </p>
            <Form<RefundFormValues> form={refundForm} layout="vertical">
              <Form.Item
                name="amountYuan"
                label="退款金额（元）"
                rules={[
                  { required: true, message: '请输入退款金额' },
                  {
                    validator: (_, value: number | undefined) => {
                      if (value === undefined) return Promise.resolve();
                      const max = refundableFen / 100;
                      if (value <= 0 || value > max) {
                        return Promise.reject(new Error(`退款金额须在 0.01 ~ ${max.toFixed(2)} 元之间`));
                      }
                      return Promise.resolve();
                    },
                  },
                ]}
              >
                <InputNumber style={{ width: '100%' }} min={0.01} precision={2} placeholder="请输入退款金额（元）" />
              </Form.Item>
              <Form.Item name="reason" label="退款原因" rules={[{ required: true, message: '请输入退款原因' }]}>
                <Input.TextArea rows={3} placeholder="请输入退款原因" />
              </Form.Item>
            </Form>
          </>
        )}
      </Modal>
    </PageContainer>
  );
}

function canRefund(order: Order): boolean {
  return (order.status === 2 || order.status === 6) && order.amount - order.refundAmount > 0;
}
