package com.onepay.user.adapter.controller;

import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.app.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户控制器：登录本管理后台的操作人员管理。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}，由 XXXAdminController 接收，
 * service 位于 {@code service/}（AdminUserService）。</p>
 */
@Tag(name = "管理端用户")
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    /**
     * 分页查询管理端用户（管理端）。
     */
    @Operation(summary = "分页查询管理端用户")
    @GetMapping
    public PageResponse<AdminUserVo> page(@Valid AdminUserPageQueryDto request) {
        return PageResponse.of(adminUserService.page(request));
    }

    /**
     * 新增管理端用户：status=1 启用，初始密码 BCrypt 哈希后存储；用户名与角色创建后不可变。
     */
    @Operation(summary = "新增管理端用户")
    @PostMapping
    public ApiResponse<AdminUserVo> create(@Valid @RequestBody AdminUserCreateReqDto request) {
        return ApiResponse.success(adminUserService.create(request));
    }

    /**
     * 编辑管理端用户基础信息（name/email/phone；username/role 不可变，status 不经此修改）。
     */
    @Operation(summary = "编辑管理端用户")
    @PutMapping("/{username}")
    public ApiResponse<AdminUserVo> update(@PathVariable(name = "username") String username,
                                                @Valid @RequestBody AdminUserUpdateReqDto request) {
        return ApiResponse.success(adminUserService.update(username, request));
    }

    /**
     * 启用/禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用（7003）。
     */
    @Operation(summary = "启用/禁用管理端用户")
    @PostMapping("/{username}/toggle-status")
    public ApiResponse<AdminUserVo> toggleStatus(@PathVariable(name = "username") String username) {
        return ApiResponse.success(adminUserService.toggleStatus(username));
    }

    /**
     * 重置密码：新密码 BCrypt 哈希后存储，无出参数据。
     */
    @Operation(summary = "重置管理端用户密码")
    @PostMapping("/{username}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable(name = "username") String username,
                                           @Valid @RequestBody AdminUserResetPasswordDto request) {
        adminUserService.resetPassword(username, request);
        return ApiResponse.success(null);
    }
}
