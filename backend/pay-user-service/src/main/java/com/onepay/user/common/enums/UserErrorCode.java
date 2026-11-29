package com.onepay.user.common.enums;

import com.onepay.common.exception.ErrorCode;

/**
 * 用户服务错误码：7xxx 段，段位分配见 docs/error-codes.md。
 * <p>管理端用户 7001-7003；普通用户 7101。两类用户完全独立，互不混用。</p>
 */
public enum UserErrorCode implements ErrorCode {

    ADMIN_USERNAME_EXISTS(7001, "管理端用户名已存在"),
    ADMIN_USER_NOT_FOUND(7002, "管理端用户不存在"),
    ADMIN_SUPER_PROTECTED(7003, "超级管理员不可禁用"),
    CUSTOMER_USER_NOT_FOUND(7101, "普通用户不存在");

    private final int code;
    private final String message;

    UserErrorCode(int code, String message) {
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
