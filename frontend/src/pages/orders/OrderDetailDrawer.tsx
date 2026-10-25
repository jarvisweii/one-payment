import { useEffect, useState } from 'react';
import { Descriptions, Drawer, Spin, Table, Tabs } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { OrderStatusTag, RefundStatusTag } from '@/components/StatusTag';
import { getOrder, listOrderRefunds } from '@/api/orderService';
import { formatDateTime, formatYuan } from '@/utils/format';
import { CHANNEL_NAME_MAP, ORDER_STATUS_MAP } from '@/utils/status';
import { PAY_TYPE_DESC } from '@/types/order';
import type { Order } from '@/types/order';
import type { Refund, RefundStatus } from '@/types/refund';

interface OrderDetailDrawerProps {
  open: boolean;
  orderNo?: string;
  onClose: () => void;
}

export default function OrderDetailDrawer({ open, orderNo, onClose }: OrderDetailDrawerProps) {
  const [order, setOrder] = useState<Order | null>(null);
  const [refunds, setRefunds] = useState<Refund[]>([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!open || !orderNo) return;
    setLoading(true);
    setOrder(null);
    Promise.all([getOrder(orderNo), listOrderRefunds(orderNo)])
      .then(([o, rs]) => {
        setOrder(o);
        setRefunds(rs);
      })
      .finally(() => setLoading(false));
  }, [open, orderNo]);

  const refundColumns: ColumnsType<Refund> = [
    { title: '退款单号', dataIndex: 'id', width: 140 },
    { title: '退款金额', dataIndex: 'amountFen', width: 110, render: (v: number) => formatYuan(v) },
    { title: '原因', dataIndex: 'reason', ellipsis: true },
    { title: '状态', dataIndex: 'status', width: 100, render: (s: RefundStatus) => <RefundStatusTag status={s} /> },
    { title: '操作人', dataIndex: 'operator', width: 90 },
    { title: '申请时间', dataIndex: 'createdAt', width: 160, render: (v: string) => formatDateTime(v) },
  ];

  return (
    <Drawer title={`订单详情 ${orderNo ?? ''}`} width={680} open={open} onClose={onClose} destroyOnClose>
      {loading || !order ? (
        <Spin />
      ) : (
        <Tabs
          items={[
            {
              key: 'basic',
              label: '基本信息',
              children: (
                <Descriptions column={1} size="small" bordered>
                  <Descriptions.Item label="订单号">{order.orderNo}</Descriptions.Item>
                  <Descriptions.Item label="商户业务单号">{order.outTradeNo}</Descriptions.Item>
                  <Descriptions.Item label="商品标题">{order.subject}</Descriptions.Item>
                  <Descriptions.Item label="商户">{`${order.merchantName}（${order.merchantId}）`}</Descriptions.Item>
                  <Descriptions.Item label="渠道">{CHANNEL_NAME_MAP[order.payChannel]}</Descriptions.Item>
                  <Descriptions.Item label="支付方式">{PAY_TYPE_DESC[order.payType] ?? '-'}</Descriptions.Item>
                  <Descriptions.Item label="订单金额">{formatYuan(order.amount)}</Descriptions.Item>
                  <Descriptions.Item label="已退款金额">{formatYuan(order.refundAmount)}</Descriptions.Item>
                  <Descriptions.Item label="币种">{order.currency}</Descriptions.Item>
                  <Descriptions.Item label="状态">
                    <OrderStatusTag status={order.status} statusDesc={order.statusDesc} />
                  </Descriptions.Item>
                  {order.errMsg && <Descriptions.Item label="失败原因">{order.errMsg}</Descriptions.Item>}
                </Descriptions>
              ),
            },
            {
              key: 'pay',
              label: '支付信息',
              children: (
                <Descriptions column={1} size="small" bordered>
                  <Descriptions.Item label="渠道流水号">{order.channelOrderNo || '-'}</Descriptions.Item>
                  <Descriptions.Item label="客户端 IP">{order.clientIp}</Descriptions.Item>
                  <Descriptions.Item label="回调地址">{order.notifyUrl}</Descriptions.Item>
                  <Descriptions.Item label="支付时间">{formatDateTime(order.payTime)}</Descriptions.Item>
                  <Descriptions.Item label="状态说明">
                    {ORDER_STATUS_MAP[order.status].label}
                  </Descriptions.Item>
                </Descriptions>
              ),
            },
            {
              key: 'timeline',
              label: '时间线',
              children: (
                <Descriptions column={1} size="small" bordered>
                  <Descriptions.Item label="创建时间">{formatDateTime(order.createdAt)}</Descriptions.Item>
                  <Descriptions.Item label="失效时间">{formatDateTime(order.expireTime)}</Descriptions.Item>
                  <Descriptions.Item label="支付时间">{formatDateTime(order.payTime)}</Descriptions.Item>
                  <Descriptions.Item label="关闭时间">{formatDateTime(order.closeTime)}</Descriptions.Item>
                  <Descriptions.Item label="更新时间">{formatDateTime(order.updatedAt)}</Descriptions.Item>
                </Descriptions>
              ),
            },
            {
              key: 'refunds',
              label: '退款记录',
              children: (
                <Table<Refund>
                  rowKey="id"
                  size="small"
                  columns={refundColumns}
                  dataSource={refunds}
                  pagination={false}
                  scroll={{ x: 700 }}
                  locale={{ emptyText: '暂无退款记录' }}
                />
              ),
            },
          ]}
        />
      )}
    </Drawer>
  );
}
