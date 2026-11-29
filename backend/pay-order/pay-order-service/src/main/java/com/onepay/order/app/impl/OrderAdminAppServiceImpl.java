package com.onepay.order.app.impl;

import com.onepay.order.app.OrderAdminAppService;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.PageResult;
import com.onepay.order.domain.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单管理端应用服务实现（app 层编排）：业务实现委托领域服务 {@link OrderService}，
 * 出参为领域对象 Do，前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class OrderAdminAppServiceImpl implements OrderAdminAppService {

    private final OrderService orderService;

    @Override
    public PageResult<OrderDo> page(OrderPageQuery query) {
        return orderService.page(query.page(), query.size(),
                new com.onepay.order.domain.repository.OrderPageQuery(
                        query.orderNo(), query.merchantNo(), query.outTradeNo(), query.status(),
                        query.payChannel(), query.payType(), query.subject(), query.channelOrderNo(),
                        query.createdAtFrom(), query.createdAtTo()));
    }
}
