package com.onepay.merchant.common.enums;

import com.onepay.common.exception.ErrorCode;

/**
 * 商户服务错误码：2xxx 段，段位分配见 docs/error-codes.md。
 */
public enum MerchantErrorCode implements ErrorCode {

    MERCHANT_NOT_FOUND(2001, "商户不存在"),
    MERCHANT_STATUS_ERROR(2002, "商户状态异常"),
    MERCHANT_KEY_PAIR_MISSING(2003, "商户密钥对缺失");

    private final int code;
    private final String message;

    MerchantErrorCode(int code, String message) {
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
