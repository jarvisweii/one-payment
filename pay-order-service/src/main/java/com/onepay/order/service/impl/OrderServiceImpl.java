package com.onepay.order.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.common.page.Page;
import com.onepay.order.common.enums.OrderErrorCode;
import com.onepay.order.common.enums.OrderType;
import com.onepay.order.converter.OrderDtoConverter;
import com.onepay.order.converter.OrderEntityConverter;
import com.onepay.order.dto.OrderBatchCreateReqDTO;
import com.onepay.order.dto.OrderBatchCreateRespDTO;
import com.onepay.order.dto.OrderCreateReqDTO;
import com.onepay.order.dto.OrderCreateRespDTO;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.persistence.repository.OrderPageQuery;
import com.onepay.order.persistence.repository.OrderRepository;
import com.onepay.order.service.OrderService;
import com.onepay.order.service.domain.Order;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
 * 订单服务实现（分表口径 2026-10-23）：校验入参、生成单号，经 Repository 完成
 * t_order 单表读写；查询为单表分页 + 单源实体组装。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderEntityConverter entityConverter;
    private final OrderDtoConverter dtoConverter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateRespDTO create(OrderCreateReqDTO request) {

        if (existsByMerchantAndOutTradeNo(request.getMerchantId(), request.getOutTradeNo())) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + request.getOutTradeNo());
        }

        // 创建校验由领域工厂（Order.create）承载，转换器 default 方法委托 create
        Order order = buildOrder(request);

        // 单表 insert（同事务）：平台单号撞 uk_order_no 属技术性冲突，不做换号重试（save 无重试语义）
        OrderEntity entity = entityConverter.toEntity(order);
        save(entity);

        // 统一扁平响应（2026-10-23 定案）：手工 builder 组装，状态为该类型域状态码 + 描述
        return buildOrderCreateRespDTO(order);
    }

    private Order buildOrder(OrderCreateReqDTO request) {
        return Order.create(request.getMerchantId(),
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
    public OrderBatchCreateRespDTO createBatch(OrderBatchCreateReqDTO request) {
        // 防御校验：上限与 controller @Size 口径一致（单批最多 100 条、不允许空批）
        if (request.getOrders() == null || request.getOrders().isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单列表不能为空");
        }
        if (request.getOrders().size() > 100) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "单批最多100条");
        }
        long merchantId = request.getOrders().getFirst().getMerchantId();

        Set<Long> merchantIds = request.getOrders().stream().map(OrderCreateReqDTO::getMerchantId).collect(Collectors.toSet());
        if (merchantIds.size() != 1) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "批量订单必须是同一个商户且商户ID合法");
        }
        // 组装与校验统一委托领域工厂（经 toDomains 逐元素调 Order.create），
        // 任一单失败即整批回滚（原子语义，见接口 Javadoc）
        List<Order> orders = request.getOrders().stream().map(this::buildOrder).toList();

        // 业务查重：商户单号重复属业务冲突，整批失败（save 前逐单预检）
        List<String> outOrderNos = orders.stream().map(Order::getOutTradeNo).toList();
        List<String> existsOutOrderNos = existsAnyByMerchantAndOutTradeNos(merchantId, outOrderNos);
        if (!existsOutOrderNos.isEmpty()) {
            throw new BusinessException(OrderErrorCode.ORDER_DUPLICATE_OUT_TRADE_NO,
                    "商户订单号已存在: " + String.join(",", existsOutOrderNos));
        }

        // 逐单 insert：主键逐单回填到实体（从表 order_id 关联依赖主键），同事务内任一单失败整批回滚
        List<OrderCreateRespDTO> created = new ArrayList<>(orders.size());
        List<OrderEntity> orderEntities = new ArrayList<>(orders.size());
        for (Order order : orders) {
            orderEntities.add(entityConverter.toEntity(order));
            created.add(buildOrderCreateRespDTO(order));
        }
        save(orderEntities);

        return OrderBatchCreateRespDTO.builder()
                .orders(created)
                .successCount(created.size())
                .build();
    }

    private OrderCreateRespDTO buildOrderCreateRespDTO(Order order) {
        return OrderCreateRespDTO.builder()
                .orderType(OrderType.ORDER.getCode())
                .orderNo(order.getOrderNo())
                .outTradeNo(order.getOutTradeNo())
                .merchantId(order.getMerchantId())
                .amount(order.getAmount())
                .status(order.getStatus().getCode())
                .statusDesc(order.getStatus().getDesc())
                .build();
    }

    @Override
    public OrderQueryRespDTO findByOrderNo(String orderNo) {
        OrderEntity entity = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        return dtoConverter.toQueryDTO(entity);
    }

    /**
     * 分页查询订单（单表口径）：过滤字段经 {@link OrderPageQueryReqDTO} 承载，
     * 映射为仓储查询条件 {@link OrderPageQuery}（createdAt 为 yyyy-MM-dd HH:mm:ss 字符串），
     * 按 created_at 倒序。
     */
    @Override
    public Page<OrderQueryRespDTO> page(OrderPageQueryReqDTO request) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        var query = new OrderPageQuery(
                request.getOrderNo(),
                request.getMerchantId(),
                request.getOutTradeNo(),
                request.getStatus(),
                request.getPayChannel(),
                request.getPayType(),
                request.getSubject(),
                request.getChannelOrderNo(),
                request.getCreatedAtFrom() == null ? null
                        : LocalDateTime.parse(request.getCreatedAtFrom(), fmt),
                request.getCreatedAtTo() == null ? null
                        : LocalDateTime.parse(request.getCreatedAtTo(), fmt));
        var result = orderRepository.page(request.getPage(), request.getSize(), query);
        List<OrderQueryRespDTO> list = result.getRecords().stream()
                .map(dtoConverter::toQuerySimpleDTO)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.getTotal(), list);
    }

    /**
     * 单表落库（无重试语义）：insert 撞唯一键后按调用方 catch 处理——
     * 单笔与批量均为整单/整批冲突失败（商户单号重复 → 3003、平台单号撞 uk_order_no → SystemException"订单号重复"）。
     */
    private void save(OrderEntity entity) {
        try {
            orderRepository.save(entity);
        } catch (DuplicateKeyException e) {
            throw new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复");
        }
    }

    /**
     * 批量落库：逐单调 {@link #save(OrderEntity)}（唯一键冲突口径与单笔一致：
     * 撞 uk_order_no → SystemException"订单号重复"，无重试语义）。
     */
    private void save(List<OrderEntity> entities) {
        entities.forEach(this::save);
    }


    private boolean existsByMerchantAndOutTradeNo(Long merchantId, String outTradeNo) {
        return orderRepository.existsByMerchantAndOutTradeNo(merchantId, outTradeNo);
    }

    private List<String> existsAnyByMerchantAndOutTradeNos(Long merchantId, List<String> outTradeNos) {
        return orderRepository.existsAnyByMerchantAndOutTradeNos(merchantId, outTradeNos);
    }
}
