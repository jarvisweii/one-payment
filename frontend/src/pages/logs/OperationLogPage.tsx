import { useCallback, useEffect, useState } from 'react';
import { App, Button, DatePicker, Form, Input, Select, Space, Table } from 'antd';
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table';
import dayjs from 'dayjs';
import { RedoOutlined, SearchOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { pageLogs } from '@/api/logService';
import { formatDateTime } from '@/utils/format';
import type { LogPageQuery, OperationLog } from '@/types/log';

const MODULE_OPTIONS = ['订单管理', '退款管理', '商户管理', '渠道管理', '系统设置', '用户管理'].map((m) => ({
  value: m,
  label: m,
}));

interface FilterFormValues {
  operator?: string;
  module?: string;
  time?: [dayjs.Dayjs, dayjs.Dayjs];
}

export default function OperationLogPage() {
  const [form] = Form.useForm<FilterFormValues>();
  const { message } = App.useApp();

  const [data, setData] = useState<OperationLog[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [filters, setFilters] = useState<FilterFormValues>({});

  const load = useCallback(
    async (p: number, s: number, f: FilterFormValues) => {
      setLoading(true);
      try {
        const query: LogPageQuery = {
          page: p,
          size: s,
          operator: f.operator,
          module: f.module,
          timeFrom: f.time?.[0]?.startOf('day').toISOString(),
          timeTo: f.time?.[1]?.endOf('day').toISOString(),
        };
        const result = await pageLogs(query);
        setData(result.list);
        setTotal(result.total);
        setPage(p);
        setSize(s);
      } catch (e) {
        message.error(e instanceof Error ? e.message : '加载日志失败');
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

  const columns: ColumnsType<OperationLog> = [
    { title: '时间', dataIndex: 'time', width: 170, render: (v: string) => formatDateTime(v) },
    { title: '操作人', dataIndex: 'operator', width: 110 },
    { title: '模块', dataIndex: 'module', width: 120 },
    { title: '操作', dataIndex: 'action', width: 140 },
    { title: '对象', dataIndex: 'target', ellipsis: true },
    { title: 'IP', dataIndex: 'ip', width: 140 },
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
    <PageContainer title="操作日志" subtitle="后台操作审计记录（只读）">
      <Form<FilterFormValues> form={form} layout="inline" style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="operator" label="操作人">
          <Input placeholder="支持模糊匹配" allowClear style={{ width: 160 }} />
        </Form.Item>
        <Form.Item name="module" label="模块">
          <Select placeholder="全部模块" options={MODULE_OPTIONS} allowClear style={{ width: 140 }} />
        </Form.Item>
        <Form.Item name="time" label="时间范围">
          <DatePicker.RangePicker />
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

      <Table<OperationLog>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        pagination={pagination}
        expandable={{
          expandedRowRender: (record) => (
            <span>
              {record.detail}
            </span>
          ),
        }}
        scroll={{ x: 1000 }}
      />
    </PageContainer>
  );
}
