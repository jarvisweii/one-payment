package com.onepay.order.app.impl;

import com.onepay.common.page.PageResult;
import com.onepay.order.app.OrderAppService;
import com.onepay.order.app.converter.OrderCmdConverter;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.service.OrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单应用服务实现（app 层编排）：事务边界、Cmd → Do 转换（converter）、
 * 领域服务委托。业务规则全部在领域服务中；出参为领域对象 Do。
 */
@Service
@RequiredArgsConstructor
public class OrderAppServiceImpl implements OrderAppService {

    private final OrderService orderService;
    private final OrderCmdConverter cmdConverter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDo create(OrderCreateCmd cmd) {
        return orderService.create(cmdConverter.toDo(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderDo> createBatch(List<OrderCreateCmd> cmds) {
        return orderService.createBatch(cmds.stream().map(cmdConverter::toDo).toList());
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
