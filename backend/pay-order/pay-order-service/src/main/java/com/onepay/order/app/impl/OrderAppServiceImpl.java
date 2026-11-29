package com.onepay.order.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.order.app.OrderAppService;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单应用服务实现（app 层编排；分表口径 2026-10-23）：入参 Cmd 委托领域工厂组装 Do，
 * 经领域仓储接口（infrastructure 实现）完成 t_order 单表读写；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderAppServiceImpl implements OrderAppService {

    private final OrderRepository orderRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDo create(OrderCreateCmd cmd) {

        if (orderRepository.existsByMerchantNoAndOutTradeNo(cmd.merchantNo(), cmd.outTradeNo())) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + cmd.outTradeNo());
        }

        // 创建校验由领域工厂（OrderDo.create）承载，组装在 app 编排层直接委托工厂
        OrderDo order = OrderDo.create(cmd.merchantNo(), cmd.outTradeNo(), cmd.payChannel(),
                cmd.payType(), cmd.amount(), cmd.subject(), cmd.notifyUrl(),
                cmd.currency(), cmd.expireTime());

        // 单表 insert（同事务）：平台单号撞 uk_order_no 属技术性冲突，不做换号重试（save 无重试语义）
        save(order);

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderDo> createBatch(List<OrderCreateCmd> cmds) {
        // 防御校验：上限与 controller @Size 口径一致（单批最多 100 条、不允许空批）
        if (cmds == null || cmds.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单列表不能为空");
        }
        if (cmds.size() > 100) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单批最多100条");
        }
        int merchantNo = cmds.getFirst().merchantNo();

        // 组装与校验统一委托领域工厂，任一单失败即整批回滚（原子语义，见接口 Javadoc）
        List<OrderDo> orders = cmds.stream()
                .map(cmd -> OrderDo.create(cmd.merchantNo(), cmd.outTradeNo(), cmd.payChannel(),
                        cmd.payType(), cmd.amount(), cmd.subject(), cmd.notifyUrl(),
                        cmd.currency(), cmd.expireTime()))
                .toList();

        // 业务查重：商户单号重复属业务冲突，整批失败（save 前逐单预检）
        List<String> outTradeNos = orders.stream().map(OrderDo::getOutTradeNo).toList();
        List<String> existsOutTradeNos = orderRepository
                .existsAnyByMerchantNoAndOutTradeNos(merchantNo, outTradeNos);
        if (!existsOutTradeNos.isEmpty()) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + String.join(",", existsOutTradeNos));
        }

        // 逐单 insert（实现内逐单回填主键），同事务内任一单失败整批回滚
        saveBatch(orders);

        return orders;
    }

    @Override
    public OrderDo findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
    }

    @Override
    public PageResult<OrderDo> page(OrderPageQuery query) {
        return orderRepository.page(query.page(), query.size(),
                new com.onepay.order.domain.repository.OrderPageQuery(
                        query.orderNo(), query.merchantNo(), query.outTradeNo(), query.status(),
                        query.payChannel(), query.payType(), query.subject(), query.channelOrderNo(),
                        query.createdAtFrom(), query.createdAtTo()));
    }

    /**
     * 单表落库（无重试语义）：insert 撞唯一键后按调用方 catch 处理——
     * 商户单号重复已在预检拦截（3003）、平台单号撞 uk_order_no → SystemException"订单号重复"。
     */
    private void save(OrderDo order) {
        try {
            orderRepository.save(order);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
    }

    /**
     * 批量落库：实现内逐单 insert（唯一键冲突口径与单笔一致：
     * 撞 uk_order_no → SystemException"订单号重复"，无重试语义）。
     */
    private void saveBatch(List<OrderDo> orders) {
        try {
            orderRepository.save(orders);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
    }
}
