package com.onepay.user.controller;

import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.user.dto.AdminUserCreateReqDTO;
import com.onepay.user.dto.AdminUserPageQueryReqDTO;
import com.onepay.user.dto.AdminUserResetPasswordReqDTO;
import com.onepay.user.dto.AdminUserRespDTO;
import com.onepay.user.dto.AdminUserUpdateReqDTO;
import com.onepay.user.service.AdminUserService;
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
    public PageResponse<AdminUserRespDTO> page(@Valid AdminUserPageQueryReqDTO request) {
        return PageResponse.of(adminUserService.page(request));
    }

    /**
     * 新增管理端用户：status=1 启用，初始密码 BCrypt 哈希后存储；用户名与角色创建后不可变。
     */
    @Operation(summary = "新增管理端用户")
    @PostMapping
    public ApiResponse<AdminUserRespDTO> create(@Valid @RequestBody AdminUserCreateReqDTO request) {
        return ApiResponse.success(adminUserService.create(request));
    }

    /**
     * 编辑管理端用户基础信息（name/email/phone；username/role 不可变，status 不经此修改）。
     */
    @Operation(summary = "编辑管理端用户")
    @PutMapping("/{id}")
    public ApiResponse<AdminUserRespDTO> update(@PathVariable(name = "id") Long id,
                                                @Valid @RequestBody AdminUserUpdateReqDTO request) {
        return ApiResponse.success(adminUserService.update(id, request));
    }

    /**
     * 启用/禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用（7003）。
     */
    @Operation(summary = "启用/禁用管理端用户")
    @PostMapping("/{id}/toggle-status")
    public ApiResponse<AdminUserRespDTO> toggleStatus(@PathVariable(name = "id") Long id) {
        return ApiResponse.success(adminUserService.toggleStatus(id));
    }

    /**
     * 重置密码：新密码 BCrypt 哈希后存储，无出参数据。
     */
    @Operation(summary = "重置管理端用户密码")
    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable(name = "id") Long id,
                                           @Valid @RequestBody AdminUserResetPasswordReqDTO request) {
        adminUserService.resetPassword(id, request);
        return ApiResponse.success(null);
    }
}
