package com.onepay.order.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.order.adapter.dto.OrderBatchCreateReqDto;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.vo.OrderBatchCreateVo;
import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.OrderService;
import com.onepay.order.app.converter.OrderVoConverter;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.enums.OrderType;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单服务实现（app 层编排；分表口径 2026-10-23）：校验入参、经领域工厂生成单号，
 * 经领域仓储接口（infrastructure 实现）完成 t_order 单表读写；查询为单表分页 + 领域模型出参组装。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderVoConverter dtoConverter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateVo create(OrderCreateReqDto request) {

        if (existsByMerchantNoAndOutTradeNo(request.getMerchantNo(), request.getOutTradeNo())) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + request.getOutTradeNo());
        }

        // 创建校验由领域工厂（OrderDo.create）承载，组装在 app 层直接委托工厂
        OrderDo order = buildOrder(request);

        // 单表 insert（同事务）：平台单号撞 uk_order_no 属技术性冲突，不做换号重试（save 无重试语义）
        save(order);

        // 统一扁平响应（2026-10-23 定案）：手工 builder 组装，状态为该类型域状态码 + 描述
        return buildOrderCreateVo(order);
    }

    private OrderDo buildOrder(OrderCreateReqDto request) {
        return OrderDo.create(request.getMerchantNo(),
                request.getOutTradeNo(),
                request.getPayChannel(),
                request.getPayType(),
                request.getAmount(),
                request.getSubject(),
                request.getNotifyUrl(),
                request.getCurrency(),
                request.getExpireTime()
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderBatchCreateVo createBatch(OrderBatchCreateReqDto request) {
        // 防御校验：上限与 controller @Size 口径一致（单批最多 100 条、不允许空批）
        if (request.getOrders() == null || request.getOrders().isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单列表不能为空");
        }
        if (request.getOrders().size() > 100) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单批最多100条");
        }
        int merchantNo = request.getOrders().getFirst().getMerchantNo();

        Set<Integer> merchantNos = request.getOrders().stream()
                .map(OrderCreateReqDto::getMerchantNo).collect(Collectors.toSet());
        if (merchantNos.size() != 1) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "批量订单必须是同一个商户且商户ID合法");
        }
        // 组装与校验统一委托领域工厂逐元素调 OrderDo.create，
        // 任一单失败即整批回滚（原子语义，见接口 Javadoc）
        List<OrderDo> orders = request.getOrders().stream().map(this::buildOrder).toList();

        // 业务查重：商户单号重复属业务冲突，整批失败（save 前逐单预检）
        List<String> outOrderNos = orders.stream().map(OrderDo::getOutTradeNo).toList();
        List<String> existsOutOrderNos = orderRepository
                .existsAnyByMerchantNoAndOutTradeNos(merchantNo, outOrderNos);
        if (!existsOutOrderNos.isEmpty()) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + String.join(",", existsOutOrderNos));
        }

        // 逐单 insert（实现内逐单回填主键），同事务内任一单失败整批回滚
        List<OrderCreateVo> created = new ArrayList<>(orders.size());
        for (OrderDo order : orders) {
            created.add(buildOrderCreateVo(order));
        }
        saveBatch(orders);

        return OrderBatchCreateVo.builder()
                .orders(created)
                .successCount(created.size())
                .build();
    }

    private OrderCreateVo buildOrderCreateVo(OrderDo order) {
        return OrderCreateVo.builder()
                .orderType(OrderType.ORDER.getCode())
                .orderNo(order.getOrderNo())
                .outTradeNo(order.getOutTradeNo())
                .merchantNo(order.getMerchantNo())
                .amount(order.getAmount())
                .status(order.getStatus().getCode())
                .statusDesc(order.getStatus().getDesc())
                .build();
    }

    @Override
    public OrderQueryVo findByOrderNo(String orderNo) {
        OrderDo order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        return dtoConverter.toQueryVo(order);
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

    private boolean existsByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo) {
        return orderRepository.existsByMerchantNoAndOutTradeNo(merchantNo, outTradeNo);
    }
}
