package com.onepay.user.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 重置管理端用户密码请求：新密码最短6位，服务端 BCrypt 哈希后存储。
 */
@Schema(description = "重置管理端用户密码请求")
@Data
public class AdminUserResetPasswordDto {

    @Schema(description = "新密码（服务端 BCrypt 哈希后存储，最短6位）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, message = "密码最短6位")
    private String newPassword;
}
