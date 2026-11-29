package com.onepay.user.app.model;

/**
 * 重置密码命令（app 层编排入参）：username 定位用户，newPassword 为原始密码，
 * BCrypt 哈希由 app 编排层完成后经领域行为 {@code AdminUserDo.changePassword} 落库。
 */
public record AdminUserResetPasswordCmd(
        String username,
        String newPassword) {
}
