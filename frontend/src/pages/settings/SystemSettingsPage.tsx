import { useEffect, useState } from 'react';
import { App, Button, Card, Col, Form, Input, InputNumber, Row, Select, Space, Switch, Tooltip, Typography } from 'antd';
import { SaveOutlined } from '@ant-design/icons';
import PageContainer from '@/components/PageContainer';
import { getSettings, updateSettings } from '@/api/settingsService';
import { formatDateTime } from '@/utils/format';
import { CHANNEL_NAME_MAP } from '@/utils/status';
import { useAuth } from '@/store/auth';
import type { MockPayChannel } from '@/types/order';

interface SettingsFormValues {
  platformName: string;
  logoText: string;
  serviceEmail: string;
  defaultChannel: MockPayChannel;
  orderTimeoutMinutes: number;
  refundReview: boolean;
  loginMaxFailures: number;
  passwordMinLength: number;
}

const CHANNEL_OPTIONS = (Object.keys(CHANNEL_NAME_MAP) as MockPayChannel[]).map((c) => ({
  value: c,
  label: CHANNEL_NAME_MAP[c],
}));

export default function SystemSettingsPage() {
  const [form] = Form.useForm<SettingsFormValues>();
  const { message } = App.useApp();
  const { user: currentUser } = useAuth();
  const isAdmin = currentUser?.role === 'ADMIN';
  const [updatedAt, setUpdatedAt] = useState<string>('');
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    setLoading(true);
    getSettings()
      .then((s) => {
        form.setFieldsValue({
          platformName: s.platformName,
          logoText: s.logoText,
          serviceEmail: s.serviceEmail,
          defaultChannel: s.defaultChannel,
          orderTimeoutMinutes: s.orderTimeoutMinutes,
          refundReview: s.refundReview,
          loginMaxFailures: s.loginMaxFailures,
          passwordMinLength: s.passwordMinLength,
        });
        setUpdatedAt(s.updatedAt);
      })
      .catch((e: unknown) => message.error(e instanceof Error ? e.message : '加载设置失败'))
      .finally(() => setLoading(false));
  }, [form, message]);

  const handleSave = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      const saved = await updateSettings({
        ...values,
        updatedAt,
      });
      setUpdatedAt(saved.updatedAt);
      message.success('系统设置已保存');
    } catch (e) {
      message.error(e instanceof Error ? e.message : '保存失败');
    } finally {
      setSaving(false);
    }
  };

  return (
    <PageContainer
      title="系统设置"
      subtitle="平台信息、交易规则与安全策略"
      extra={
        <Space>
          <Typography.Text type="secondary">最近更新：{formatDateTime(updatedAt)}</Typography.Text>
          <Tooltip title={isAdmin ? '' : '仅管理员可修改'}>
            <Button type="primary" icon={<SaveOutlined />} disabled={!isAdmin} loading={saving} onClick={() => void handleSave()}>
              保存
            </Button>
          </Tooltip>
        </Space>
      }
    >
      <Form<SettingsFormValues> form={form} layout="vertical" disabled={loading}>
        <Row gutter={16}>
          <Col span={12}>
            <Card title="平台信息" style={{ marginBottom: 16 }}>
              <Form.Item name="platformName" label="平台名称" rules={[{ required: true, message: '请输入平台名称' }]}>
                <Input placeholder="统一支付平台" disabled={!isAdmin} />
              </Form.Item>
              <Form.Item name="logoText" label="Logo 文案" rules={[{ required: true, message: '请输入 Logo 文案' }]}>
                <Input placeholder="OnePay" disabled={!isAdmin} />
              </Form.Item>
              <Form.Item
                name="serviceEmail"
                label="客服邮箱"
                rules={[
                  { required: true, message: '请输入客服邮箱' },
                  { type: 'email', message: '邮箱格式不正确' },
                ]}
              >
                <Input placeholder="service@onepay.cn" disabled={!isAdmin} />
              </Form.Item>
              <Form.Item name="defaultChannel" label="默认支付渠道" rules={[{ required: true, message: '请选择默认渠道' }]}>
                <Select options={CHANNEL_OPTIONS} disabled={!isAdmin} />
              </Form.Item>
            </Card>
          </Col>
          <Col span={12}>
            <Card title="交易规则" style={{ marginBottom: 16 }}>
              <Form.Item
                name="orderTimeoutMinutes"
                label="订单超时时间（分钟）"
                rules={[{ required: true, message: '请输入超时时间' }]}
                extra="超时未支付的订单将被自动关闭"
              >
                <InputNumber style={{ width: '100%' }} min={1} max={1440} precision={0} disabled={!isAdmin} />
              </Form.Item>
              <Form.Item
                name="refundReview"
                label="退款需人工审批"
                valuePropName="checked"
                extra="开启后退款申请需管理员审批；关闭则直接退款成功"
              >
                <Switch checkedChildren="开" unCheckedChildren="关" disabled={!isAdmin} />
              </Form.Item>
            </Card>
            <Card title="安全策略" style={{ marginBottom: 16 }}>
              <Form.Item
                name="loginMaxFailures"
                label="登录最大失败次数"
                rules={[{ required: true, message: '请输入最大失败次数' }]}
                extra="连续失败达到该次数后锁定账号"
              >
                <InputNumber style={{ width: '100%' }} min={1} max={20} precision={0} disabled={!isAdmin} />
              </Form.Item>
              <Form.Item
                name="passwordMinLength"
                label="密码最小长度"
                rules={[{ required: true, message: '请输入密码最小长度' }]}
              >
                <InputNumber style={{ width: '100%' }} min={6} max={32} precision={0} disabled={!isAdmin} />
              </Form.Item>
            </Card>
          </Col>
        </Row>
      </Form>
      {!isAdmin && (
        <Typography.Text type="warning">
          <Tooltip title="仅管理员可修改">当前角色为运营，仅可查看系统设置</Tooltip>
        </Typography.Text>
      )}
    </PageContainer>
  );
}
