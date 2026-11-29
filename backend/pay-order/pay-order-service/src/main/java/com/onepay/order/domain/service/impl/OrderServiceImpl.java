package com.onepay.order.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.common.page.PageResult;
import com.onepay.common.util.OrderNoGenerator;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.service.OrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 订单领域服务实现：承载订单业务规则（字段校验、默认值、单号生成、查重与撞键口径）与读写编排。
 * <p>本类是 domain 层唯一的 Spring 豁免点（@Service 注册、注入领域仓储接口）。</p>
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    @Override
    public OrderDo create(OrderDo input) {
        initialize(input);
        if (orderRepository.existsByMerchantNoAndOutTradeNo(input.getMerchantNo(), input.getOutTradeNo())) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + input.getOutTradeNo());
        }
        save(input);
        return input;
    }

    @Override
    public List<OrderDo> createBatch(List<OrderDo> orders) {
        // 防御校验：上限与 controller @Size 口径一致（单批最多 100 条、不允许空批）
        if (orders == null || orders.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单列表不能为空");
        }
        if (orders.size() > 100) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单批最多100条");
        }
        orders.forEach(this::initialize);
        int merchantNo = orders.getFirst().getMerchantNo();
        if (orders.stream().map(OrderDo::getMerchantNo).distinct().count() != 1) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "批量订单必须是同一个商户且商户ID合法");
        }
        // 业务查重：商户单号重复属业务冲突，整批失败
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

    @Override
    public OrderDo findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
    }

    @Override
    public PageResult<OrderDo> page(int page, int size, OrderPageQuery query) {
        return orderRepository.page(page, size, query);
    }

    /**
     * 创建前置校验与默认值（单笔 / 批量共用）。
     */
    private void initialize(OrderDo order) {
        if (order.getMerchantNo() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "merchantNo非法");
        }
        if (order.getOutTradeNo() == null || order.getOutTradeNo().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "outTradeNo不能为空");
        }
        if (order.getAmount() == null || order.getAmount() <= 0) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "订单金额必须大于0");
        }
        if (order.getAmount() > OrderDo.MAX_AMOUNT) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "订单金额超限，最大一亿元");
        }
        if (order.getPayChannel() == null || order.getPayChannel() < 1 || order.getPayChannel() > 3) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "支付渠道非法");
        }
        if (order.getPayType() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "payType不能为空");
        }
        if (order.getSubject() == null || order.getSubject().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "subject不能为空");
        }
        order.setOrderNo(OrderNoGenerator.generate());
        order.setStatus(OrderStatus.WAIT_PAY);
        order.setRefundAmount(0L);
        order.setCurrency(order.getCurrency() == null || order.getCurrency().isBlank()
                ? "CNY" : order.getCurrency());
        order.setNotifyUrl(order.getNotifyUrl() == null ? "" : order.getNotifyUrl());
        order.setChannelOrderNo("");
        order.setErrCode("");
        order.setErrMsg("");
    }

    /**
     * 单表落库：平台单号撞 uk_order_no 属技术性冲突，不做换号重试。
     */
    private void save(OrderDo order) {
        try {
            orderRepository.save(order);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
    }
}
