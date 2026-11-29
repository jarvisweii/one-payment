package com.onepay.order.app.model;

import java.time.LocalDateTime;

/**
 * 订单分页查询（app 层读查询）：过滤字段全部可空；
 * 时间为解析后的 LocalDateTime（adapter 层完成字符串解析）。
 */
public record OrderPageQuery(
        int page,
        int size,
        String orderNo,
        Integer merchantNo,
        String outTradeNo,
        Integer status,
        Integer payChannel,
        Integer payType,
        String subject,
        String channelOrderNo,
        LocalDateTime createdAtFrom,
        LocalDateTime createdAtTo) {
}
