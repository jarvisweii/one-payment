package com.onepay.order.app.model;

import java.time.LocalDateTime;

/**
 * 创建订单命令（app 层编排入参）：orderNo 由领域工厂 {@code OrderDo.create} 生成，
 * 创建校验由领域工厂承载。
 */
public record OrderCreateCmd(
        Integer merchantNo,
        String outTradeNo,
        Integer payChannel,
        Integer payType,
        Long amount,
        String subject,
        String notifyUrl,
        String currency,
        LocalDateTime expireTime) {
}
