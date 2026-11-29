package com.onepay.user.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增管理端用户请求：status 由平台置 1 启用；密码为初始明文，服务端 BCrypt 哈希后存储。
 * <p>用户名与角色创建后不可变（编辑端点不接收这两个字段）。</p>
 */
@Schema(description = "新增管理端用户请求")
@Data
public class AdminUserCreateReqDto {

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名最长50字符")
    private String username;

    @Schema(description = "姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名最长64字符")
    private String name;

    @Schema(description = "角色：1-管理员 2-运营", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色不能为空")
    @Min(value = 1, message = "角色非法：1-管理员 2-运营")
    @Max(value = 2, message = "角色非法：1-管理员 2-运营")
    private Integer role;

    @Schema(description = "邮箱")
    @Email(message = "邮箱格式非法")
    private String email;

    @Schema(description = "手机号")
    @Size(max = 32, message = "手机号最长32字符")
    private String phone;

    @Schema(description = "初始密码（服务端 BCrypt 哈希后存储，最短6位）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码最短6位")
    private String password;
}
