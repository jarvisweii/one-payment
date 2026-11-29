package com.onepay.order.service;

import com.onepay.common.page.Page;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;

/**
 * 订单管理端服务：分页查询订单。
 * <p>管理端 service 统一命名 {@code XXXAdminService}，位于 {@code service/admin/}，
 * 与 {@code XXXAdminController} 对应；客户端口径仍留在 {@code OrderService}。</p>
 */
public interface OrderAdminService {

    /**
     * 分页查询订单（分表口径：只查 t_order，结构上不可能混入代付/退款）。
     * <p>入参 {@link OrderPageQueryReqDTO}：page/size 继承自 PageRequest，
     * 过滤字段为 t_order 常用列、全部可空；按 created_at 倒序。</p>
     */
    Page<OrderQueryRespDTO> page(OrderPageQueryReqDTO request);
}
