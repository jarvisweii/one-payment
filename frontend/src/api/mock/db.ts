import type { Merchant } from '@/types/merchant';
import type { Channel } from '@/types/channel';
import type { User } from '@/types/user';
import type { MockPayChannel, Order } from '@/types/order';
import type { Refund } from '@/types/refund';
import type { SystemSettings } from '@/types/settings';
import type { OperationLog } from '@/types/log';

export interface MockMerchantKeyPair {
  merchantNo: number;
  type: 1 | 2;
  publicKey: string;
  hasPrivateKey: boolean;
  createdAt: string;
}

export const db = {
  merchants: [] as Merchant[],
  /** 商户密钥对存储，按 merchantNo 关联 */
  merchantKeyPairs: [] as MockMerchantKeyPair[],
  channels: [] as Channel[],
  users: [] as User[],
  orders: [] as Order[],
  refunds: [] as Refund[],
  settings: null as unknown as SystemSettings,
  opLogs: [] as OperationLog[],
  idSeq: 0,
};

export function nextId(): number {
  db.idSeq += 1;
  return db.idSeq;
}

export function pushOpLog(log: Omit<OperationLog, 'id' | 'time'>): void {
  db.opLogs.unshift({ id: `LOG${String(nextId()).padStart(4, '0')}`, time: now(), ...log });
}

export function now(): string {
  return new Date().toISOString();
}

function daysAgoAt(days: number, hour: number, minute: number): string {
  const d = new Date();
  d.setDate(d.getDate() - days);
  d.setHours(hour, minute, 0, 0);
  return d.toISOString();
}

function pad(n: number, width: number): string {
  return String(n).padStart(width, '0');
}

function seedMerchants(): void {
  const rows: Array<[string, string, string, string, number, Merchant['status']]> = [
    // name, contact, email, phone, feeRate(万分比), status
    ['星辰电商', '李星河', 'li@xingchen.com', '13800000001', 60, 1],
    ['云上旅行', '王云', 'wang@yunlv.com', '13800000002', 55, 1],
    ['便利蜂小店', '赵敏', 'zhao@bianlifeng.com', '13800000003', 38, 0],
    ['麦香烘焙坊', '陈小麦', 'chen@maixiang.com', '13800000004', 45, 2],
  ];
  rows.forEach(([name, contact, email, phone, feeRate, status], i) => {
    const createdAt = daysAgoAt(120 + i * 30, 9, 30);
    db.merchants.push({
      id: 1001 + i,
      merchantNo: 20250101 + i * 137,
      name,
      contact,
      phone,
      email,
      feeRate,
      appId: `app_${pad(1000000000 + i * 7919, 10)}`,
      status,
      statusDesc: status === 1 ? '启用' : status === 0 ? '待审核' : '禁用',
      auditTime: status === 1 || status === 2 ? daysAgoAt(118 + i * 30, 10, 15) : undefined,
      auditBy: status === 1 || status === 2 ? 'admin' : undefined,
      createdAt,
      updatedAt: daysAgoAt(30 + i, 9, 30),
    });
    if (status === 1) {
      seedKeyPairs(db.merchants[i]);
    }
  });
}

function seedKeyPairs(merchant: Merchant): void {
  db.merchantKeyPairs.push(
    {
      merchantNo: merchant.merchantNo,
      type: 1,
      publicKey: `MOCK-RSA2048-PUBLIC-${merchant.merchantNo}-M`,
      hasPrivateKey: true,
      createdAt: merchant.createdAt,
    },
    {
      merchantNo: merchant.merchantNo,
      type: 2,
      publicKey: `MOCK-RSA2048-PUBLIC-${merchant.merchantNo}-P`,
      hasPrivateKey: true,
      createdAt: merchant.createdAt,
    },
  );
}

function seedChannels(): void {
  const rows: Array<[MockPayChannel, string, boolean, number, boolean, boolean, boolean]> = [
    ['WECHAT', '微信支付', true, 40, true, true, true],
    ['ALIPAY', '支付宝', true, 35, true, true, true],
    ['UNIONPAY', '银联', true, 25, true, true, false],
    ['SANDBOX', '沙箱通道', true, 0, true, false, false],
  ];
  rows.forEach(([code, name, enabled, weight, hasAppId, hasMchId, hasApiKey], i) => {
    db.channels.push({
      code,
      name,
      enabled,
      weight,
      config: {
        appId: hasAppId ? `wx${pad(7000000000 + i, 10)}` : undefined,
        mchId: hasMchId ? pad(1900000000 + i, 10) : undefined,
        apiKey: hasApiKey ? `key_${pad(5566778899 + i * 31, 20)}` : undefined,
      },
      updatedAt: daysAgoAt(3, 14, 20 + i),
    });
  });
}

function seedUsers(): void {
  const rows: Array<[string, string, 'ADMIN' | 'OPERATOR', string, string, User['status'], number]> = [
    ['admin', '系统管理员', 'ADMIN', 'admin@onepay.cn', '13900000001', 'ACTIVE', 0],
    ['operator', '运营小张', 'OPERATOR', 'zhang@onepay.cn', '13900000002', 'ACTIVE', 1],
    ['operator2', '运营小李', 'OPERATOR', 'li@onepay.cn', '13900000003', 'ACTIVE', 2],
    ['audit01', '审计员甲', 'OPERATOR', 'audit01@onepay.cn', '13900000004', 'DISABLED', 5],
    ['audit02', '审计员乙', 'OPERATOR', 'audit02@onepay.cn', '13900000005', 'DISABLED', 20],
    ['ops_temp', '临时运营', 'OPERATOR', 'temp@onepay.cn', '13900000006', 'DISABLED', 45],
  ];
  rows.forEach(([username, name, role, email, phone, status, createdDaysAgo], i) => {
    db.users.push({
      id: `U${pad(101 + i, 4)}`,
      username,
      name,
      role,
      email,
      phone,
      status,
      createdAt: daysAgoAt(createdDaysAgo, 10, 15),
      lastLoginAt: status === 'ACTIVE' ? daysAgoAt(i % 2, 8, 45 + i) : undefined,
    });
  });
}

const SUBJECTS = ['会员月卡', '会员年卡', '商品订单', '充值套餐', '流量包', '课程订阅', '工具授权', '仓储服务费'];

/** 数值状态分布：多数支付成功，混合其余终态/中间态（对齐 OrderStatus 0-6） */
const STATUS_PLAN: number[] = [2, 2, 2, 2, 2, 2, 2, 0, 3, 4, 6, 5];

const CHANNEL_PLAN: MockPayChannel[] = ['WECHAT', 'ALIPAY', 'UNIONPAY', 'SANDBOX'];

const PAY_TYPE_PLAN: number[] = [1, 2, 3];

function formatDay(iso: string): string {
  return iso.slice(0, 10).replace(/-/g, '');
}

function seedOrders(): void {
  for (let i = 0; i < 120; i += 1) {
    const dayOffset = i % 7;
    const hour = 8 + (i % 12);
    const minute = (i * 17) % 60;
    const createdAt = daysAgoAt(dayOffset, hour, minute);
    const merchant = db.merchants[i % db.merchants.length];
    const payChannel = CHANNEL_PLAN[i % 4];
    const payType = PAY_TYPE_PLAN[i % 3];
    const amount = 500 + ((i * 733) % 9500);
    const status = STATUS_PLAN[i % STATUS_PLAN.length];
    const paid = status === 2 || status === 5 || status === 6;
    const refundAmount = status === 5 ? amount : status === 6 ? Math.round(amount / 2) : 0;
    const updatedAt = paid ? createdAt : status === 4 ? createdAt : createdAt;
    const order: Order = {
      orderNo: `ORD${formatDay(createdAt)}${pad(i + 1, 4)}`,
      outTradeNo: `OT${pad(900000000 + i, 12)}`,
      merchantNo: merchant.merchantNo,
      merchantName: merchant.name,
      payChannel: payChannel as unknown as Order['payChannel'],
      payType,
      status,
      statusDesc: '',
      amount,
      refundAmount,
      currency: 'CNY',
      subject: SUBJECTS[i % SUBJECTS.length],
      notifyUrl: 'https://api.merchant.example.com/pay/notify',
      channelOrderNo: paid ? `4200${pad(100000000000 + i * 17, 16)}` : '',
      errCode: status === 3 ? 'CHANNEL_DECLINED' : undefined,
      errMsg: status === 3 ? '渠道返回交易失败' : undefined,
      expireTime: status === 0 ? daysAgoAt(dayOffset, 23, 59) : undefined,
      payTime: paid ? createdAt : undefined,
      closeTime: status === 4 ? createdAt : undefined,
      createdAt,
      updatedAt,
    };
    db.orders.push(order);
  }
  db.orders.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
}

function seedRefunds(): void {
  const refundable = db.orders.filter((o) => o.status === 6 || o.status === 5 || o.status === 2);
  const reasons = ['用户申请退款', '重复支付', '商品缺货', '误操作支付', '协商退款'];
  const statuses: Refund['status'][] = [
    'SUCCESS',
    'SUCCESS',
    'SUCCESS',
    'APPLIED',
    'REJECTED',
    'SUCCESS',
    'APPLIED',
    'REJECTED',
  ];
  for (let i = 0; i < 8; i += 1) {
    const order = refundable[i * 3];
    if (!order) break;
    const status = statuses[i];
    const createdAt = daysAgoAt(i % 5, 11, (i * 13) % 60);
    db.refunds.push({
      id: `RFND${pad(2001 + i, 4)}`,
      orderNo: order.orderNo,
      amountFen: Math.round(order.amount / 2),
      reason: reasons[i % reasons.length],
      status,
      operator: i % 2 === 0 ? 'admin' : 'operator',
      createdAt,
      processedAt: status === 'APPLIED' ? undefined : createdAt,
    });
  }
}

function seedSettings(): void {
  db.settings = {
    platformName: '统一支付平台',
    logoText: 'OnePay',
    serviceEmail: 'service@onepay.cn',
    defaultChannel: 'WECHAT',
    orderTimeoutMinutes: 30,
    refundReview: true,
    loginMaxFailures: 5,
    passwordMinLength: 8,
    updatedAt: daysAgoAt(2, 16, 40),
  };
}

function seedOpLogs(): void {
  const modules = ['订单管理', '退款管理', '商户管理', '渠道管理', '系统设置', '用户管理'];
  const actions = ['查询订单', '关闭订单', '创建退款', '更新商户费率', '切换渠道开关', '更新系统参数', '禁用用户'];
  for (let i = 0; i < 20; i += 1) {
    const operator = i % 3 === 0 ? 'admin' : 'operator';
    db.opLogs.push({
      id: `LOG${pad(1000 + i, 4)}`,
      time: daysAgoAt(i % 6, 9 + (i % 8), (i * 23) % 60),
      operator,
      module: modules[i % modules.length],
      action: actions[i % actions.length],
      target: `#TARGET${pad(3001 + i, 4)}`,
      detail: `操作人 ${operator} 执行了「${actions[i % actions.length]}」`,
      ip: `192.168.1.${(i % 200) + 2}`,
    });
  }
}

export function seedDb(): void {
  if (db.merchants.length > 0) return;
  seedMerchants();
  seedChannels();
  seedUsers();
  seedOrders();
  seedRefunds();
  seedSettings();
  seedOpLogs();
}
