package com.onepay.user.app.model;

/**
 * 编辑管理端用户命令（app 层编排入参）：username 定位用户；
 * username / role 创建后不可变，status 不可经此修改。
 */
public record AdminUserUpdateCmd(
        String username,
        String name,
        String email,
        String phone) {
}
