package com.onepay.common.exception;

/**
 * 全局错误码契约：各服务实现自己的码段枚举，段位分配见 docs/error-codes.md。
 */
public interface ErrorCode {

    int getCode();

    String getMessage();
}
