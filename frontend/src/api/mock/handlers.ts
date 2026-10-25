import { registerHandler, ok, fail } from '@/api/client';
import { db, pushOpLog, now } from '@/api/mock/db';
import type { LoginResult } from '@/types/auth';
import type {
  Order,
  OrderPageQuery,
  OrderStats,
  DailyTrendPoint,
  ChannelSharePoint,
  PayChannel,
} from '@/types/order';
import { ORDER_STATUS_DESC } from '@/types/order';
import type { Refund, RefundPageQuery, CreateRefundParams } from '@/types/refund';
import type { User, UserPageQuery, SaveUserParams, ResetPasswordParams } from '@/types/user';
import type { Merchant, MerchantPageQuery, SaveMerchantParams, ResetAppSecretResult } from '@/types/merchant';
import type { Channel, UpdateChannelParams } from '@/types/channel';
import type { SystemSettings } from '@/types/settings';
import type { LogPageQuery, OperationLog } from '@/types/log';
import type { PageRequest, PageResponse } from '@/types/common';

/** 后端错误码语义（对齐 OrderErrorCode）：3001 订单不存在 3002 订单状态异常 3004 金额非法 */
const ERR_ORDER_NOT_FOUND = 3001;
const ERR_ORDER_STATUS = 3002;
const ERR_ORDER_AMOUNT = 3004;

export function registerMockHandlers(): void {
  registerHandler({
    method: 'POST',
    path: '/api/auth/login',
    handler: (ctx) => {
      const cred = parseLoginBody(ctx.body);
      const user = db.users.find((u) => u.username === cred.username);
      const expected = cred.username === 'admin' ? 'admin123' : 'operator123';
      if (!user || user.status === 'DISABLED' || cred.password !== expected) {
        return fail<LoginResult>('用户名或密码错误，或账号已禁用');
      }
      const result: LoginResult = {
        token: `mock-token-${user.id}-${Date.now()}`,
        user: { id: user.id, username: user.username, name: user.name, role: user.role },
      };
      user.lastLoginAt = now();
      return ok(result);
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/dashboard/stats',
    handler: () => ok<OrderStats>(computeTodayStats()),
  });

  registerHandler({
    method: 'GET',
    path: '/api/dashboard/trend',
    handler: () => ok<DailyTrendPoint[]>(computeTrend()),
  });

  registerHandler({
    method: 'GET',
    path: '/api/dashboard/channel-share',
    handler: () => ok<ChannelSharePoint[]>(computeChannelShare()),
  });

  registerHandler({
    method: 'GET',
    path: '/api/orders',
    handler: (ctx) => {
      const q = ctx.query;
      const query: OrderPageQuery = {
        page: Number(q.get('page') ?? 1),
        size: Number(q.get('size') ?? 10),
        orderNo: q.get('orderNo') ?? undefined,
        merchantId: q.get('merchantId') ? Number(q.get('merchantId')) : undefined,
        payChannel: (q.get('payChannel') ?? undefined) as OrderPageQuery['payChannel'],
        status: q.get('status') ? Number(q.get('status')) : undefined,
        createdAtFrom: q.get('createdAtFrom') ?? undefined,
        createdAtTo: q.get('createdAtTo') ?? undefined,
      };
      return ok<PageResponse<Order>>(pageOrders(query));
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/orders/export',
    handler: (ctx) => {
      const q = ctx.query;
      const query: Omit<OrderPageQuery, 'page' | 'size'> = {
        orderNo: q.get('orderNo') ?? undefined,
        merchantId: q.get('merchantId') ? Number(q.get('merchantId')) : undefined,
        payChannel: (q.get('payChannel') ?? undefined) as OrderPageQuery['payChannel'],
        status: q.get('status') ? Number(q.get('status')) : undefined,
        createdAtFrom: q.get('createdAtFrom') ?? undefined,
        createdAtTo: q.get('createdAtTo') ?? undefined,
      };
      return ok<Order[]>(filterOrders(query));
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/orders/:orderNo',
    handler: (ctx) => {
      const order = db.orders.find((o) => o.orderNo === ctx.pathParams.orderNo);
      return order ? ok<Order>(withDesc(order)) : fail<Order>(ERR_ORDER_NOT_FOUND, '订单不存在');
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/orders/:orderNo/close',
    handler: (ctx) => {
      const order = db.orders.find((o) => o.orderNo === ctx.pathParams.orderNo);
      if (!order) return fail<Order>(ERR_ORDER_NOT_FOUND, '订单不存在');
      if (order.status !== 0 && order.status !== 1) {
        return fail<Order>(ERR_ORDER_STATUS, '仅待支付或支付中订单可关闭');
      }
      order.status = 4;
      order.closeTime = now();
      order.updatedAt = now();
      pushOpLog({
        operator: 'admin',
        module: '订单管理',
        action: '关闭订单',
        target: order.orderNo,
        detail: `关闭订单 ${order.orderNo}`,
        ip: '127.0.0.1',
      });
      return ok<Order>(withDesc(order));
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/orders/:orderNo/refunds',
    handler: (ctx) => ok<Refund[]>(db.refunds.filter((r) => r.orderNo === ctx.pathParams.orderNo)),
  });

  registerHandler({
    method: 'GET',
    path: '/api/refunds',
    handler: (ctx) => {
      const q = ctx.query;
      const query: RefundPageQuery = {
        page: Number(q.get('page') ?? 1),
        size: Number(q.get('size') ?? 10),
        refundId: q.get('refundId') ?? undefined,
        orderNo: q.get('orderNo') ?? undefined,
        status: (q.get('status') ?? undefined) as RefundPageQuery['status'],
      };
      return ok<PageResponse<Refund>>(pageRefunds(query));
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/refunds',
    handler: (ctx) => {
      const body = parseRefundBody(ctx.body);
      if (!body) return fail<Refund>(ERR_ORDER_AMOUNT, '参数错误');
      const order = db.orders.find((o) => o.orderNo === body.orderNo);
      if (!order) return fail<Refund>(ERR_ORDER_NOT_FOUND, '订单不存在');
      const refundable = order.amount - order.refundAmount;
      if (refundable <= 0) return fail<Refund>(ERR_ORDER_STATUS, '订单无可退款金额');
      if (body.amountFen <= 0 || body.amountFen > refundable) {
        return fail<Refund>(ERR_ORDER_AMOUNT, `退款金额须在 0.01 ~ ${(refundable / 100).toFixed(2)} 元之间`);
      }
      const review = db.settings.refundReview;
      const refund: Refund = {
        id: `RFND${String(db.refunds.length + 2001).padStart(4, '0')}`,
        orderNo: order.orderNo,
        amountFen: body.amountFen,
        reason: body.reason,
        status: review ? 'APPLIED' : 'SUCCESS',
        operator: 'admin',
        createdAt: now(),
        processedAt: review ? undefined : now(),
      };
      db.refunds.unshift(refund);
      if (!review) applyRefundToOrder(order, refund.amountFen);
      pushOpLog({
        operator: refund.operator,
        module: '退款管理',
        action: '创建退款',
        target: refund.id,
        detail: `订单 ${order.orderNo} 退款 ${(refund.amountFen / 100).toFixed(2)} 元（${review ? '待审批' : '免审批，已直接退款'}）`,
        ip: '127.0.0.1',
      });
      return ok<Refund>(refund);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/refunds/:id/approve',
    handler: (ctx) => {
      const refund = db.refunds.find((r) => r.id === ctx.pathParams.id);
      if (!refund) return fail<Refund>(ERR_ORDER_NOT_FOUND, '退款单不存在');
      if (refund.status !== 'APPLIED') return fail<Refund>(ERR_ORDER_STATUS, '仅待审批的退款单可审批');
      const order = db.orders.find((o) => o.orderNo === refund.orderNo);
      refund.status = 'SUCCESS';
      refund.processedAt = now();
      if (order) applyRefundToOrder(order, refund.amountFen);
      pushOpLog({
        operator: 'admin',
        module: '退款管理',
        action: '审批退款',
        target: refund.id,
        detail: `退款单 ${refund.id} 审批通过`,
        ip: '127.0.0.1',
      });
      return ok<Refund>(refund);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/refunds/:id/reject',
    handler: (ctx) => {
      const refund = db.refunds.find((r) => r.id === ctx.pathParams.id);
      if (!refund) return fail<Refund>(ERR_ORDER_NOT_FOUND, '退款单不存在');
      if (refund.status !== 'APPLIED') return fail<Refund>(ERR_ORDER_STATUS, '仅待审批的退款单可驳回');
      refund.status = 'REJECTED';
      refund.processedAt = now();
      pushOpLog({
        operator: 'admin',
        module: '退款管理',
        action: '驳回退款',
        target: refund.id,
        detail: `退款单 ${refund.id} 已驳回`,
        ip: '127.0.0.1',
      });
      return ok<Refund>(refund);
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/users',
    handler: (ctx) => {
      const query = parseUserQuery(ctx.query);
      return ok<PageResponse<User>>(pageList(filterUsers(query), query.page, query.size));
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/users',
    handler: (ctx) => {
      const body = parseSaveUserBody(ctx.body);
      if (!body) return fail<User>(400, '参数错误');
      if (!body.id && db.users.some((u) => u.username === body.username)) {
        return fail<User>(400, '用户名已存在');
      }
      let saved: User;
      if (body.id) {
        const existing = db.users.find((u) => u.id === body.id);
        if (!existing) return fail<User>(404, '用户不存在');
        existing.name = body.name;
        existing.role = body.role;
        existing.email = body.email;
        existing.phone = body.phone;
        existing.status = body.status;
        saved = existing;
      } else {
        saved = {
          id: `U${String(db.users.length + 101).padStart(4, '0')}`,
          username: body.username,
          name: body.name,
          role: body.role,
          email: body.email,
          phone: body.phone,
          status: body.status,
          createdAt: now(),
        };
        db.users.push(saved);
      }
      pushOpLog({
        operator: 'admin',
        module: '用户管理',
        action: body.id ? '编辑用户' : '新增用户',
        target: saved.username,
        detail: `${body.id ? '编辑' : '新增'}用户 ${saved.username}（${saved.name}）`,
        ip: '127.0.0.1',
      });
      return ok<User>(saved);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/users/:id/toggle-status',
    handler: (ctx) => {
      const user = db.users.find((u) => u.id === ctx.pathParams.id);
      if (!user) return fail<User>(404, '用户不存在');
      if (user.username === 'admin') return fail<User>(403, '不能停用超级管理员');
      user.status = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
      pushOpLog({
        operator: 'admin',
        module: '用户管理',
        action: user.status === 'ACTIVE' ? '启用用户' : '停用用户',
        target: user.username,
        detail: `用户 ${user.username} 已${user.status === 'ACTIVE' ? '启用' : '停用'}`,
        ip: '127.0.0.1',
      });
      return ok<User>(user);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/users/:id/reset-password',
    handler: (ctx) => {
      const user = db.users.find((u) => u.id === ctx.pathParams.id);
      if (!user) return fail<null>(404, '用户不存在');
      const body = parseResetPasswordBody(ctx.body);
      if (!body || body.newPassword.length < db.settings.passwordMinLength) {
        return fail<null>(400, `密码长度不能少于 ${db.settings.passwordMinLength} 位`);
      }
      pushOpLog({
        operator: 'admin',
        module: '用户管理',
        action: '重置密码',
        target: user.username,
        detail: `重置用户 ${user.username} 的密码`,
        ip: '127.0.0.1',
      });
      return ok<null>(null);
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/merchants',
    handler: (ctx) => {
      const query = parseMerchantQuery(ctx.query);
      return ok<PageResponse<Merchant>>(pageList(filterMerchants(query), query.page, query.size));
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/merchants',
    handler: (ctx) => {
      const body = parseSaveMerchantBody(ctx.body);
      if (!body) return fail<Merchant>(400, '参数错误');
      if (body.feeRate < 0 || body.feeRate > 10000) {
        return fail<Merchant>(ERR_ORDER_AMOUNT, '费率须在 0 ~ 100% 之间');
      }
      let saved: Merchant;
      if (body.id) {
        const existing = db.merchants.find((m) => m.id === body.id);
        if (!existing) return fail<Merchant>(404, '商户不存在');
        existing.name = body.name;
        existing.contactName = body.contactName;
        existing.contactEmail = body.contactEmail;
        existing.contactPhone = body.contactPhone;
        existing.feeRate = body.feeRate;
        existing.status = body.status;
        saved = existing;
      } else {
        saved = {
          id: `M${String(db.merchants.length + 1001).padStart(4, '0')}`,
          name: body.name,
          appId: `app_${String(1000000000 + db.merchants.length * 7919).padStart(10, '0')}`,
          appSecret: `sk_${String(9876543210 + db.merchants.length * 123456).padStart(16, '0')}`,
          contactName: body.contactName,
          contactEmail: body.contactEmail,
          contactPhone: body.contactPhone,
          feeRate: body.feeRate,
          status: body.status,
          balanceFen: 0,
          createdAt: now(),
        };
        db.merchants.push(saved);
      }
      pushOpLog({
        operator: 'admin',
        module: '商户管理',
        action: body.id ? '编辑商户' : '新增商户',
        target: saved.name,
        detail: `${body.id ? '编辑' : '新增'}商户 ${saved.name}，费率 ${(saved.feeRate / 100).toFixed(2)}%`,
        ip: '127.0.0.1',
      });
      return ok<Merchant>(saved);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/merchants/:id/toggle-status',
    handler: (ctx) => {
      const merchant = db.merchants.find((m) => m.id === ctx.pathParams.id);
      if (!merchant) return fail<Merchant>(404, '商户不存在');
      merchant.status = merchant.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
      pushOpLog({
        operator: 'admin',
        module: '商户管理',
        action: merchant.status === 'ACTIVE' ? '启用商户' : '停用商户',
        target: merchant.name,
        detail: `商户 ${merchant.name} 已${merchant.status === 'ACTIVE' ? '启用' : '停用'}`,
        ip: '127.0.0.1',
      });
      return ok<Merchant>(merchant);
    },
  });

  registerHandler({
    method: 'POST',
    path: '/api/merchants/:id/reset-secret',
    handler: (ctx) => {
      const merchant = db.merchants.find((m) => m.id === ctx.pathParams.id);
      if (!merchant) return fail<ResetAppSecretResult>(404, '商户不存在');
      merchant.appSecret = `sk_${String(Date.now()).padEnd(16, '7').slice(0, 16)}`;
      pushOpLog({
        operator: 'admin',
        module: '商户管理',
        action: '重置密钥',
        target: merchant.name,
        detail: `重置商户 ${merchant.name}（${merchant.appId}）的 appSecret`,
        ip: '127.0.0.1',
      });
      return ok<ResetAppSecretResult>({ appId: merchant.appId, appSecret: merchant.appSecret });
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/channels',
    handler: () => ok<Channel[]>([...db.channels]),
  });

  registerHandler({
    method: 'PUT',
    path: '/api/channels/:code',
    handler: (ctx) => {
      const body = parseUpdateChannelBody(ctx.pathParams.code, ctx.body);
      const channel = db.channels.find((c) => c.code === ctx.pathParams.code);
      if (!channel || !body) return fail<Channel>(404, '渠道不存在');
      channel.enabled = body.enabled;
      channel.weight = body.weight;
      channel.config = body.config;
      channel.updatedAt = now();
      pushOpLog({
        operator: 'admin',
        module: '渠道管理',
        action: '更新渠道配置',
        target: channel.code,
        detail: `更新渠道 ${channel.name} 配置（${body.enabled ? '启用' : '停用'}，权重 ${body.weight}）`,
        ip: '127.0.0.1',
      });
      return ok<Channel>(channel);
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/settings',
    handler: () => ok<SystemSettings>({ ...db.settings }),
  });

  registerHandler({
    method: 'PUT',
    path: '/api/settings',
    handler: (ctx) => {
      const body = parseSettingsBody(ctx.body);
      if (!body) return fail<SystemSettings>(400, '参数错误');
      if (body.orderTimeoutMinutes <= 0 || body.loginMaxFailures <= 0 || body.passwordMinLength < 6) {
        return fail<SystemSettings>(400, '交易规则或安全策略参数非法');
      }
      db.settings = { ...body, updatedAt: now() };
      pushOpLog({
        operator: 'admin',
        module: '系统设置',
        action: '更新系统参数',
        target: 'system-settings',
        detail: '更新平台信息/交易规则/安全策略',
        ip: '127.0.0.1',
      });
      return ok<SystemSettings>({ ...db.settings });
    },
  });

  registerHandler({
    method: 'GET',
    path: '/api/logs',
    handler: (ctx) => {
      const query = parseLogQuery(ctx.query);
      return ok<PageResponse<OperationLog>>(pageList(filterLogs(query), query.page, query.size));
    },
  });
}

function withDesc(order: Order): Order {
  return { ...order, statusDesc: ORDER_STATUS_DESC[order.status] ?? `未知状态(${order.status})` };
}

function applyRefundToOrder(order: Order, amountFen: number): void {
  order.refundAmount += amountFen;
  order.status = order.refundAmount >= order.amount ? 5 : 6;
  order.updatedAt = now();
}

function pageList<T>(list: T[], page: number, size: number): PageResponse<T> {
  const start = (page - 1) * size;
  const slice = list.slice(start, start + size);
  return {
    list: slice,
    total: list.length,
    page,
    size,
    totalPage: size === 0 ? 0 : Math.ceil(list.length / size),
  };
}

function filterOrders(query: Omit<OrderPageQuery, 'page' | 'size'>): Order[] {
  return db.orders.filter((o) => {
    if (query.orderNo && !o.orderNo.includes(query.orderNo)) return false;
    if (query.merchantId !== undefined && o.merchantId !== query.merchantId) return false;
    if (query.payChannel && o.payChannel !== query.payChannel) return false;
    if (query.status !== undefined && o.status !== query.status) return false;
    if (query.createdAtFrom && o.createdAt < query.createdAtFrom) return false;
    if (query.createdAtTo && o.createdAt > query.createdAtTo) return false;
    return true;
  });
}

function pageOrders(query: OrderPageQuery): PageResponse<Order> {
  return pageList(filterOrders(query).map(withDesc), query.page, query.size);
}

function filterRefunds(query: Omit<RefundPageQuery, 'page' | 'size'>): Refund[] {
  return db.refunds.filter((r) => {
    if (query.refundId && !r.id.includes(query.refundId)) return false;
    if (query.orderNo && !r.orderNo.includes(query.orderNo)) return false;
    if (query.status && r.status !== query.status) return false;
    return true;
  });
}

function pageRefunds(query: RefundPageQuery): PageResponse<Refund> {
  return pageList(filterRefunds(query), query.page, query.size);
}

function filterUsers(query: UserPageQuery): User[] {
  return db.users.filter((u) => {
    if (query.username && !u.username.includes(query.username)) return false;
    if (query.name && !u.name.includes(query.name)) return false;
    if (query.role && u.role !== query.role) return false;
    if (query.status && u.status !== query.status) return false;
    return true;
  });
}

function filterMerchants(query: MerchantPageQuery): Merchant[] {
  return db.merchants.filter((m) => {
    if (query.name && !m.name.includes(query.name)) return false;
    if (query.appId && !m.appId.includes(query.appId)) return false;
    if (query.status && m.status !== query.status) return false;
    return true;
  });
}

function filterLogs(query: LogPageQuery): OperationLog[] {
  return db.opLogs.filter((l) => {
    if (query.operator && !l.operator.includes(query.operator)) return false;
    if (query.module && l.module !== query.module) return false;
    if (query.timeFrom && l.time < query.timeFrom) return false;
    if (query.timeTo && l.time > query.timeTo) return false;
    return true;
  });
}

function parsePageQuery(q: URLSearchParams): PageRequest {
  return { page: Number(q.get('page') ?? 1), size: Number(q.get('size') ?? 10) };
}

function parseUserQuery(q: URLSearchParams): UserPageQuery {
  return {
    ...parsePageQuery(q),
    username: q.get('username') ?? undefined,
    name: q.get('name') ?? undefined,
    role: (q.get('role') ?? undefined) as UserPageQuery['role'],
    status: (q.get('status') ?? undefined) as UserPageQuery['status'],
  };
}

function parseMerchantQuery(q: URLSearchParams): MerchantPageQuery {
  return {
    ...parsePageQuery(q),
    name: q.get('name') ?? undefined,
    appId: q.get('appId') ?? undefined,
    status: (q.get('status') ?? undefined) as MerchantPageQuery['status'],
  };
}

function parseLogQuery(q: URLSearchParams): LogPageQuery {
  return {
    ...parsePageQuery(q),
    operator: q.get('operator') ?? undefined,
    module: q.get('module') ?? undefined,
    timeFrom: q.get('timeFrom') ?? undefined,
    timeTo: q.get('timeTo') ?? undefined,
  };
}

function parseLoginBody(body: unknown): { username: string; password: string } {
  if (typeof body !== 'object' || body === null) return { username: '', password: '' };
  const obj = body as Record<string, unknown>;
  return {
    username: typeof obj.username === 'string' ? obj.username : '',
    password: typeof obj.password === 'string' ? obj.password : '',
  };
}

function parseRefundBody(body: unknown): CreateRefundParams | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (typeof obj.orderNo !== 'string' || typeof obj.amountFen !== 'number' || typeof obj.reason !== 'string') {
    return undefined;
  }
  return { orderNo: obj.orderNo, amountFen: obj.amountFen, reason: obj.reason };
}

function parseSaveUserBody(body: unknown): SaveUserParams | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (
    typeof obj.username !== 'string' ||
    typeof obj.name !== 'string' ||
    typeof obj.role !== 'string' ||
    typeof obj.email !== 'string' ||
    typeof obj.phone !== 'string' ||
    typeof obj.status !== 'string'
  ) {
    return undefined;
  }
  return {
    id: typeof obj.id === 'string' ? obj.id : undefined,
    username: obj.username,
    name: obj.name,
    role: obj.role as SaveUserParams['role'],
    email: obj.email,
    phone: obj.phone,
    status: obj.status as SaveUserParams['status'],
  };
}

function parseResetPasswordBody(body: unknown): ResetPasswordParams | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (typeof obj.newPassword !== 'string') return undefined;
  return { id: '', newPassword: obj.newPassword };
}

function parseSaveMerchantBody(body: unknown): SaveMerchantParams | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (
    typeof obj.name !== 'string' ||
    typeof obj.contactName !== 'string' ||
    typeof obj.contactEmail !== 'string' ||
    typeof obj.contactPhone !== 'string' ||
    typeof obj.feeRate !== 'number' ||
    typeof obj.status !== 'string'
  ) {
    return undefined;
  }
  return {
    id: typeof obj.id === 'string' ? obj.id : undefined,
    name: obj.name,
    contactName: obj.contactName,
    contactEmail: obj.contactEmail,
    contactPhone: obj.contactPhone,
    feeRate: obj.feeRate,
    status: obj.status as SaveMerchantParams['status'],
  };
}

function parseUpdateChannelBody(code: string, body: unknown): UpdateChannelParams | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (typeof obj.enabled !== 'boolean' || typeof obj.weight !== 'number' || typeof obj.config !== 'object') {
    return undefined;
  }
  const cfg = obj.config as Record<string, unknown>;
  return {
    code: code as UpdateChannelParams['code'],
    enabled: obj.enabled,
    weight: obj.weight,
    config: {
      appId: typeof cfg.appId === 'string' ? cfg.appId : undefined,
      mchId: typeof cfg.mchId === 'string' ? cfg.mchId : undefined,
      apiKey: typeof cfg.apiKey === 'string' ? cfg.apiKey : undefined,
    },
  };
}

function parseSettingsBody(body: unknown): SystemSettings | undefined {
  if (typeof body !== 'object' || body === null) return undefined;
  const obj = body as Record<string, unknown>;
  if (
    typeof obj.platformName !== 'string' ||
    typeof obj.logoText !== 'string' ||
    typeof obj.serviceEmail !== 'string' ||
    typeof obj.defaultChannel !== 'string' ||
    typeof obj.orderTimeoutMinutes !== 'number' ||
    typeof obj.refundReview !== 'boolean' ||
    typeof obj.loginMaxFailures !== 'number' ||
    typeof obj.passwordMinLength !== 'number'
  ) {
    return undefined;
  }
  return {
    platformName: obj.platformName,
    logoText: obj.logoText,
    serviceEmail: obj.serviceEmail,
    defaultChannel: obj.defaultChannel as SystemSettings['defaultChannel'],
    orderTimeoutMinutes: obj.orderTimeoutMinutes,
    refundReview: obj.refundReview,
    loginMaxFailures: obj.loginMaxFailures,
    passwordMinLength: obj.passwordMinLength,
    updatedAt: typeof obj.updatedAt === 'string' ? obj.updatedAt : now(),
  };
}

function computeTodayStats(): OrderStats {
  const today = now().slice(0, 10);
  const todayOrders = db.orders.filter((o) => o.createdAt.slice(0, 10) === today);
  const successOrders = todayOrders.filter((o) => o.status === 2 || o.status === 5 || o.status === 6);
  const todayRefunds = db.refunds.filter(
    (r) => r.createdAt.slice(0, 10) === today && r.status === 'SUCCESS',
  );
  return {
    todayAmountFen: successOrders.reduce((sum, o) => sum + o.amount, 0),
    todayOrderCount: todayOrders.length,
    todaySuccessRate: todayOrders.length === 0 ? 0 : (successOrders.length / todayOrders.length) * 100,
    todayRefundAmountFen: todayRefunds.reduce((sum, r) => sum + r.amountFen, 0),
  };
}

function computeTrend(): DailyTrendPoint[] {
  const points: DailyTrendPoint[] = [];
  for (let i = 6; i >= 0; i -= 1) {
    const d = new Date();
    d.setDate(d.getDate() - i);
    const day = d.toISOString().slice(0, 10);
    const dayOrders = db.orders.filter(
      (o) => o.createdAt.slice(0, 10) === day && o.status !== 0 && o.status !== 4,
    );
    points.push({
      date: day.slice(5),
      amountYuan: dayOrders.reduce((sum, o) => sum + o.amount, 0) / 100,
      orderCount: dayOrders.length,
    });
  }
  return points;
}

function computeChannelShare(): ChannelSharePoint[] {
  const codes: PayChannel[] = ['WECHAT', 'ALIPAY', 'UNIONPAY', 'SANDBOX'];
  return codes.map((code) => {
    const orders = db.orders.filter(
      (o) => o.payChannel === code && o.status !== 0 && o.status !== 4 && o.status !== 3,
    );
    return {
      channel: code,
      channelName: '',
      amountYuan: orders.reduce((sum, o) => sum + o.amount, 0) / 100,
    };
  });
}
