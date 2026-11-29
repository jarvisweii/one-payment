package com.onepay.order.persistence.repository;

import java.time.LocalDateTime;

/**
 * 订单分页查询条件（仓储层查询契约）：t_order 常用过滤列，
 * 全部可空（null 时不过滤）。service 负责把请求 DTO 映射到此对象。
 */
public record OrderPageQuery(
        String orderNo,
        Integer merchantNo,
        String outTradeNo,
        Integer status,
        Integer payChannel,
        Integer payType,
        String subject,
        String channelOrderNo,
        LocalDateTime createdAtFrom,
        LocalDateTime createdAtTo
) {
}
