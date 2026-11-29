package com.onepay.order.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.onepay.order.infrastructure.persistence.entity.OrderPo;

/**
 * 订单 Mapper（t_order 单表）。
 * <p>除基础 CRUD 外提供按平台单号的行锁读（{@code SELECT ... FOR UPDATE}）：
 * 支付结果回写以该锁串行化同一订单的状态推进，防止并发回调竞态。
 * 行锁只在事务内有效（autocommit 下语句结束即释放），调用方必须处于
 * {@code @Transactional} 方法中。</p>
 */
public interface OrderMapper extends BaseMapper<OrderPo> {
}
