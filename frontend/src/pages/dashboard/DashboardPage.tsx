import { Card, Col, Row, Statistic, Table, App } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useEffect, useState } from 'react';
import { Line, Pie } from '@ant-design/plots';
import { useNavigate } from 'react-router-dom';
import PageContainer from '@/components/PageContainer';
import { OrderStatusTag } from '@/components/StatusTag';
import { getChannelShare, getDashboardStats, getDashboardTrend, pageOrders } from '@/api/orderService';
import { CHANNEL_NAME_MAP } from '@/utils/status';
import { formatDateTime, formatYuan } from '@/utils/format';
import type { ChannelSharePoint, DailyTrendPoint, MockPayChannel, Order, OrderStats } from '@/types/order';

interface TrendDatum {
  date: string;
  value: number;
  type: string;
}

export default function DashboardPage() {
  const [stats, setStats] = useState<OrderStats | null>(null);
  const [trend, setTrend] = useState<DailyTrendPoint[]>([]);
  const [share, setShare] = useState<ChannelSharePoint[]>([]);
  const [latestOrders, setLatestOrders] = useState<Order[]>([]);
  const navigate = useNavigate();
  const { message } = App.useApp();

  useEffect(() => {
    let mounted = true;
    Promise.all([
      getDashboardStats(),
      getDashboardTrend(),
      getChannelShare(),
      pageOrders({ page: 1, size: 8 }),
    ])
      .then(([statsData, trendData, shareData, latest]) => {
        if (!mounted) return;
        setStats(statsData);
        setTrend(trendData);
        setShare(
          shareData
            .map((s) => ({ ...s, channelName: CHANNEL_NAME_MAP[s.channel as unknown as MockPayChannel] }))
            .filter((s) => s.amountYuan > 0),
        );
        setLatestOrders(latest.list);
      })
      .catch((e: unknown) => {
        message.error(e instanceof Error ? e.message : '加载失败');
      });
    return () => {
      mounted = false;
    };
  }, [message]);

  const trendData: TrendDatum[] = [
    ...trend.map((p) => ({ date: p.date, value: p.amountYuan, type: '交易额（元）' })),
    ...trend.map((p) => ({ date: p.date, value: p.orderCount, type: '订单数' })),
  ];

  const latestColumns: ColumnsType<Order> = [
    { title: '订单号', dataIndex: 'orderNo', width: 200 },
    { title: '商品标题', dataIndex: 'subject', ellipsis: true },
    { title: '商户', dataIndex: 'merchantName', width: 140 },
    { title: '金额', dataIndex: 'amount', width: 120, render: (v: number) => formatYuan(v) },
    {
      title: '状态',
      dataIndex: 'status',
      width: 110,
      render: (s: number, record) => <OrderStatusTag status={s} statusDesc={record.statusDesc} />,
    },
    { title: '创建时间', dataIndex: 'createdAt', width: 170, render: (v: string) => formatDateTime(v) },
  ];

  return (
    <PageContainer title="工作台" subtitle="平台经营概览">
      <Row gutter={16}>
        <Col span={6}>
          <Card>
            <Statistic title="今日交易额" value={stats ? formatYuan(stats.todayAmountFen) : '-'} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="今日订单数" value={stats ? stats.todayOrderCount : '-'} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="今日支付成功率" value={stats ? `${stats.todaySuccessRate.toFixed(2)}%` : '-'} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="今日退款金额" value={stats ? formatYuan(stats.todayRefundAmountFen) : '-'} />
          </Card>
        </Col>
      </Row>

      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col span={14}>
          <Card title="近7日交易额与订单数">
            <Line
              data={trendData}
              xField="date"
              yField="value"
              seriesField="type"
              isGroup
              smooth
              height={300}
              yAxis={[
                { title: { text: '交易额（元）' } },
                { title: { text: '订单数' }, grid: { line: { style: { strokeDasharray: '4 4' } } } },
              ]}
            />
          </Card>
        </Col>
        <Col span={10}>
          <Card title="渠道交易占比">
            <Pie
              data={share}
              angleField="amountYuan"
              colorField="channelName"
              label={{ text: 'channelName' }}
              legend={{ color: { title: true, position: 'right', rowPadding: 4 } }}
              height={300}
            />
          </Card>
        </Col>
      </Row>

      <Card title="最新订单" style={{ marginTop: 16 }} extra={<a onClick={() => navigate('/orders')}>查看全部</a>}>
        <Table<Order>
          rowKey="orderNo"
          size="small"
          columns={latestColumns}
          dataSource={latestOrders}
          pagination={false}
        />
      </Card>
    </PageContainer>
  );
}
