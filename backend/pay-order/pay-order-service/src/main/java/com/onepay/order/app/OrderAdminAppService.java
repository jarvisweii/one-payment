package com.onepay.order.app;

import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.PageResult;

/**
 * 订单管理端应用服务（app 层编排）：分页查询订单。
 * <p>入参为 Query，出参为领域对象 Do，前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface OrderAdminAppService {

    /**
     * 分页查询订单（分表口径：只查 t_order，结构上不可能混入代付 / 退款）。
     * <p>过滤字段为 t_order 常用列、全部可空；按 created_at 倒序。</p>
     */
    PageResult<OrderDo> page(OrderPageQuery query);
}
