package com.onepay.order.app.impl;

import com.onepay.common.page.Page;
import com.onepay.order.adapter.dto.OrderPageQueryDto;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.OrderAdminService;
import com.onepay.order.app.converter.OrderVoConverter;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.OrderRepository;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单管理端服务实现（app 层编排；分表口径）：单表分页 + 领域模型出参组装。
 */
@Service
@RequiredArgsConstructor
public class OrderAdminServiceImpl implements OrderAdminService {

    private final OrderRepository orderRepository;
    private final OrderVoConverter dtoConverter;

    /**
     * 分页查询订单（单表口径）：过滤字段经 {@link OrderPageQueryDto} 承载，
     * 映射为仓储查询条件 {@link OrderPageQuery}（createdAt 为 yyyy-MM-dd HH:mm:ss 字符串），
     * 按 created_at 倒序。
     */
    @Override
    public Page<OrderQueryVo> page(OrderPageQueryDto request) {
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
        List<OrderQueryVo> list = result.records().stream()
                .map(dtoConverter::toQuerySimpleVo)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.total(), list);
    }
}
