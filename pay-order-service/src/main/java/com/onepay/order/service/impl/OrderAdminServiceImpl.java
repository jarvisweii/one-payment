package com.onepay.order.service.impl;

import com.onepay.common.page.Page;
import com.onepay.order.converter.OrderDtoConverter;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.repository.OrderPageQuery;
import com.onepay.order.persistence.repository.OrderRepository;
import com.onepay.order.service.OrderAdminService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单管理端服务实现（分表口径）：单表分页 + 单源实体组装。
 */
@Service
@RequiredArgsConstructor
public class OrderAdminServiceImpl implements OrderAdminService {

    private final OrderRepository orderRepository;
    private final OrderDtoConverter dtoConverter;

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
                request.getMerchantNo(),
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
}
