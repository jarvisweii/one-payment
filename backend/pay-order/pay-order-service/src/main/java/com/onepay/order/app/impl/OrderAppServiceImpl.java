package com.onepay.order.app.impl;

import com.onepay.order.app.OrderAppService;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.PageResult;
import com.onepay.order.domain.service.OrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单应用服务实现（app 层编排）：Cmd 经领域工厂组装 Do，业务实现（查重 / 撞键口径 /
 * 仓储编排）委托领域服务 {@link OrderService}；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class OrderAppServiceImpl implements OrderAppService {

    private final OrderService orderService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDo create(OrderCreateCmd cmd) {
        return orderService.create(OrderDo.create(cmd.merchantNo(), cmd.outTradeNo(), cmd.payChannel(),
                cmd.payType(), cmd.amount(), cmd.subject(), cmd.notifyUrl(),
                cmd.currency(), cmd.expireTime()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderDo> createBatch(List<OrderCreateCmd> cmds) {
        List<OrderDo> orders = cmds.stream()
                .map(cmd -> OrderDo.create(cmd.merchantNo(), cmd.outTradeNo(), cmd.payChannel(),
                        cmd.payType(), cmd.amount(), cmd.subject(), cmd.notifyUrl(),
                        cmd.currency(), cmd.expireTime()))
                .toList();
        return orderService.createBatch(orders);
    }

    @Override
    public OrderDo findByOrderNo(String orderNo) {
        return orderService.findByOrderNo(orderNo);
    }

    @Override
    public PageResult<OrderDo> page(OrderPageQuery query) {
        return orderService.page(query.page(), query.size(),
                new com.onepay.order.domain.repository.OrderPageQuery(
                        query.orderNo(), query.merchantNo(), query.outTradeNo(), query.status(),
                        query.payChannel(), query.payType(), query.subject(), query.channelOrderNo(),
                        query.createdAtFrom(), query.createdAtTo()));
    }
}
