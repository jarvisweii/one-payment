package com.onepay.order.domain.service;

import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.PageResult;
import java.util.List;

/**
 * 订单领域服务契约：承载订单业务实现（查重、落库冲突口径、仓储编排），
 * app 层经本服务操作订单聚合，不直接依赖仓储。
 * <p>领域对象由调用方经领域工厂 {@code OrderDo.create} 组装后传入。</p>
 */
public interface OrderService {

    /**
     * 创建订单：商户单号查重（3003）→ 单表 insert；
     * 平台单号撞 uk_order_no 属技术性冲突，不做换号重试，抛"订单号重复"系统异常。
     */
    OrderDo create(OrderDo order);

    /**
     * 批量创建订单：批量查重（任一商户单号已存在 → 3003 整批拒绝）→ 逐单 insert；
     * 撞 uk_order_no 抛"订单号重复"系统异常，无重试语义。调用方以事务保证原子性。
     */
    List<OrderDo> createBatch(List<OrderDo> orders);

    /**
     * 按平台订单号查询（查不到 3001）。
     */
    OrderDo findByOrderNo(String orderNo);

    /**
     * 分页查询订单（过滤 / 排序细节由仓储承载）。
     */
    PageResult<OrderDo> page(int page, int size, OrderPageQuery query);
}
