package com.onepay.order.common.enums;

import com.onepay.common.exception.ErrorCode;

/**
 * 订单服务错误码：3xxx 段，段位分配见 docs/error-codes.md。
 */
public enum OrderErrorCode implements ErrorCode {

    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_STATUS_ERROR(3002, "订单状态异常"),
    ORDER_DUPLICATE_OUT_TRADE_NO(3003, "商户订单号已存在"),
    ORDER_AMOUNT_INVALID(3004, "订单金额非法");

    private final int code;
    private final String message;

    OrderErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public int getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
