import { useCallback, useEffect, useState } from 'react';
import { App, Card, Col, Form, Input, InputNumber, Modal, Row, Switch, Table, Typography } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import PageContainer from '@/components/PageContainer';
import { listChannels, updateChannel } from '@/api/channelService';
import { formatDateTime } from '@/utils/format';
import { useAuth } from '@/store/auth';
import type { MockPayChannel } from '@/types/order';
import type { Channel } from '@/types/channel';

const CHANNEL_NOTES: Record<MockPayChannel, string> = {
  WECHAT: '微信支付：支持扫码与 JSAPI，需配置 appId、mchId、apiKey。权重用于多渠道分流。',
  ALIPAY: '支付宝：支持当面付与手机网站支付，需配置 appId、mchId、apiKey。',
  UNIONPAY: '银联（云闪付）：需配置 appId、mchId；apiKey 可选。',
  SANDBOX: '沙箱通道：联调专用，不走真实资金流，权重固定为 0 不参与分流。',
};

interface EditFormValues {
  appId?: string;
  mchId?: string;
  apiKey?: string;
  weight: number;
}

export default function ChannelListPage() {
  const [form] = Form.useForm<EditFormValues>();
  const { message } = App.useApp();
  const { user: currentUser } = useAuth();
  const isAdmin = currentUser?.role === 'ADMIN';

  const [channels, setChannels] = useState<Channel[]>([]);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState<Channel | null>(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const list = await listChannels();
      setChannels(list);
    } catch (e) {
      message.error(e instanceof Error ? e.message : '加载渠道失败');
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleToggle = async (channel: Channel, enabled: boolean) => {
    if (!isAdmin) {
      message.warning('仅管理员可修改渠道');
      return;
    }
    try {
      await updateChannel({ code: channel.code, enabled, weight: channel.weight, config: channel.config });
      message.success(`渠道已${enabled ? '启用' : '停用'}`);
      void load();
    } catch (e) {
      message.error(e instanceof Error ? e.message : '操作失败');
    }
  };

  const openEdit = (channel: Channel) => {
    form.setFieldsValue({
      appId: channel.config.appId,
      mchId: channel.config.mchId,
      apiKey: channel.config.apiKey,
      weight: channel.weight,
    });
    setEditing(channel);
  };

  const handleSave = async () => {
    if (!editing) return;
    const values = await form.validateFields();
    setSaving(true);
    try {
      await updateChannel({
        code: editing.code,
        enabled: editing.enabled,
        weight: values.weight,
        config: { appId: values.appId, mchId: values.mchId, apiKey: values.apiKey },
      });
      message.success('渠道配置已保存');
      setEditing(null);
      void load();
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const columns: ColumnsType<Channel> = [
    { title: '渠道编码', dataIndex: 'code', width: 120 },
    { title: '渠道名称', dataIndex: 'name', width: 140 },
    {
      title: '启用',
      dataIndex: 'enabled',
      width: 90,
      render: (v: boolean, record) => (
        <Switch
          checked={v}
          checkedChildren="开"
          unCheckedChildren="关"
          disabled={!isAdmin}
          onChange={(checked) => void handleToggle(record, checked)}
        />
      ),
    },
    { title: '权重', dataIndex: 'weight', width: 90 },
    {
      title: '说明',
      key: 'note',
      render: (_, record) => (
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          {CHANNEL_NOTES[record.code]}
        </Typography.Text>
      ),
    },
    {
      title: '更新时间',
      dataIndex: 'updatedAt',
      width: 165,
      render: (v: string) => formatDateTime(v),
    },
    {
      title: '操作',
      key: 'action',
      width: 90,
      render: (_, record) => (
        <a
          onClick={() => (isAdmin ? openEdit(record) : message.warning('仅管理员可修改渠道'))}
        >
          编辑配置
        </a>
      ),
    },
  ];

  return (
    <PageContainer title="渠道管理" subtitle="支付渠道开关与参数配置">
      <Row gutter={16}>
        <Col span={24}>
          <Card size="small" style={{ marginBottom: 16 }}>
            <Typography.Text type="secondary">
              共 {channels.length} 个渠道，启用 {channels.filter((c) => c.enabled).length} 个；权重决定多渠道分流比例，沙箱通道权重固定为 0。
            </Typography.Text>
          </Card>
        </Col>
      </Row>

      <Table<Channel>
        rowKey="code"
        loading={loading}
        columns={columns}
        dataSource={channels}
        pagination={false}
        scroll={{ x: 900 }}
      />

      <Modal
        title={`编辑配置 - ${editing?.name ?? ''}`}
        open={editing !== null}
        confirmLoading={saving}
        onOk={() => void handleSave()}
        onCancel={() => setEditing(null)}
        okText="保存"
        cancelText="取消"
        destroyOnClose
      >
        <Form<EditFormValues> form={form} layout="vertical">
          <Form.Item name="appId" label="渠道 AppId">
            <Input placeholder="渠道分配的应用 ID" />
          </Form.Item>
          <Form.Item name="mchId" label="商户号（mchId）">
            <Input placeholder="渠道分配的商户号" />
          </Form.Item>
          <Form.Item name="apiKey" label="API Key">
            <Input.Password placeholder="渠道密钥（保存后不再回显明文）" autoComplete="new-password" />
          </Form.Item>
          <Form.Item
            name="weight"
            label="分流权重"
            rules={[{ required: true, message: '请输入权重' }]}
            extra="0 表示不参与分流"
          >
            <InputNumber style={{ width: '100%' }} min={0} max={100} precision={0} />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}
