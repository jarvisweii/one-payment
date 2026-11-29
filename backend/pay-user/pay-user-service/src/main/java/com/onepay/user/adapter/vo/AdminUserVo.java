package com.onepay.user.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端用户响应视图（管理端统一出参：分页/新增/编辑/启停均复用）。
 * <p>绝不含密码哈希（passwordHash）等敏感字段。</p>
 */
@Schema(description = "管理端用户响应")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserVo {

    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "角色：1-管理员 2-运营")
    private Integer role;

    @Schema(description = "角色描述")
    private String roleDesc;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "状态：1-启用 0-禁用")
    private Integer status;

    @Schema(description = "状态描述")
    private String statusDesc;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
