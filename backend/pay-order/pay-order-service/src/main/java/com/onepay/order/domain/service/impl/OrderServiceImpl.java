package com.onepay.order.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import com.onepay.order.domain.service.OrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 订单领域服务：承载订单业务实现（查重、落库冲突口径、仓储编排），
 * app 层经本服务操作订单聚合，不直接依赖仓储。
 * <p>领域对象由调用方经领域工厂 {@code OrderDo.create} 组装后传入；
 * 本类是 domain 层唯一的 Spring 豁免点（@Service 注册、注入领域仓储接口）。</p>
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    /**
     * 创建订单：商户单号查重（3003）→ 单表 insert；
     * 平台单号撞 uk_order_no 属技术性冲突，不做换号重试，抛"订单号重复"系统异常。
     */
    public OrderDo create(OrderDo order) {
        if (orderRepository.existsByMerchantNoAndOutTradeNo(
                order.getMerchantNo(), order.getOutTradeNo())) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + order.getOutTradeNo());
        }
        try {
            orderRepository.save(order);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
        return order;
    }

    /**
     * 批量创建订单：批量查重（任一商户单号已存在 → 3003 整批拒绝）→ 逐单 insert；
     * 撞 uk_order_no 抛"订单号重复"系统异常，无重试语义。调用方以事务保证原子性。
     */
    public List<OrderDo> createBatch(List<OrderDo> orders) {
        if (orders == null || orders.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单列表不能为空");
        }
        if (orders.size() > 100) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单批最多100条");
        }
        Integer merchantNo = orders.getFirst().getMerchantNo();
        List<String> outTradeNos = orders.stream().map(OrderDo::getOutTradeNo).toList();
        List<String> exists = orderRepository.existsAnyByMerchantNoAndOutTradeNos(merchantNo, outTradeNos);
        if (!exists.isEmpty()) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + String.join(",", exists));
        }
        try {
            orderRepository.save(orders);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
        return orders;
    }

    /**
     * 按平台订单号查询（查不到 3001）。
     */
    public OrderDo findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
    }

    /**
     * 分页查询订单（过滤 / 排序细节由仓储承载）。
     */
    public PageResult<OrderDo> page(int page, int size, OrderPageQuery query) {
        return orderRepository.page(page, size, query);
    }
}
