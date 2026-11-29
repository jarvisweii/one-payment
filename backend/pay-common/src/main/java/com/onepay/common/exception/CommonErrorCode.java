package com.onepay.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用错误码：1xxx 段，各服务通用。
 */
@AllArgsConstructor
@Getter
public enum CommonErrorCode implements ErrorCode {

    PARAM_ERROR(1001, "参数错误"),
    SYSTEM_ERROR(1002, "系统错误"),
    /**
     * 未授权：商户签名缺失/无效/过期、nonce 重放或商户身份与请求不一致时使用（W4）。
     */
    UNAUTHORIZED(1003, "未授权");

    private final int code;
    private final String message;
}
