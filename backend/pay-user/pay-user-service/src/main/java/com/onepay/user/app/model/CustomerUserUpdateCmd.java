package com.onepay.user.app.model;

/**
 * 编辑普通用户命令（app 层编排入参）：userNo 定位用户；
 * userNo / username / merchantNo 不可经此修改。
 */
public record CustomerUserUpdateCmd(
        Integer userNo,
        String name,
        String phone,
        String email,
        String remark) {
}
