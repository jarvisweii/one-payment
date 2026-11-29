package com.onepay.order.app.impl;

import com.onepay.order.app.OrderAdminAppService;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单管理端应用服务实现（app 层编排；分表口径）：单表分页，出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class OrderAdminAppServiceImpl implements OrderAdminAppService {

    private final OrderRepository orderRepository;

    /**
     * 分页查询订单（单表口径）：过滤字段经 app 层 {@link OrderPageQuery} 承载，
     * 映射为仓储查询条件（domain 层），按 created_at 倒序。
     */
    @Override
    public PageResult<OrderDo> page(OrderPageQuery query) {
        return orderRepository.page(query.page(), query.size(),
                new com.onepay.order.domain.repository.OrderPageQuery(
                        query.orderNo(), query.merchantNo(), query.outTradeNo(), query.status(),
                        query.payChannel(), query.payType(), query.subject(), query.channelOrderNo(),
                        query.createdAtFrom(), query.createdAtTo()));
    }
}
