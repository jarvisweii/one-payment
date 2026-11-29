package com.onepay.merchant.domain.enums;

import com.onepay.common.exception.ErrorCode;

/**
 * 商户服务错误码：2xxx 段，段位分配见 docs/error-codes.md。
 */
public enum MerchantErrorCode implements ErrorCode {

    MERCHANT_NOT_FOUND(2001, "商户不存在"),
    MERCHANT_STATUS_ERROR(2002, "商户状态异常"),
    MERCHANT_KEY_PAIR_MISSING(2003, "商户密钥对缺失"),
    MERCHANT_CHANGE_REQUEST_NOT_FOUND(2004, "商户变更流水不存在"),
    MERCHANT_CHANGE_STATUS_ERROR(2005, "商户变更流水状态异常"),
    MERCHANT_PENDING_CHANGE_EXISTS(2006, "商户存在待审核变更流水，禁止重复提交");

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
