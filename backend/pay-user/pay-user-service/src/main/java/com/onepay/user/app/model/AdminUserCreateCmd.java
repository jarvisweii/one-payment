package com.onepay.user.app.model;

/**
 * 新增管理端用户命令（app 层编排入参）：password 为原始密码，BCrypt 哈希由 app 编排层完成；
 * 创建校验由领域工厂 {@code AdminUserDo.create} 承载。
 */
public record AdminUserCreateCmd(
        String username,
        String name,
        Integer role,
        String email,
        String phone,
        String password) {
}
