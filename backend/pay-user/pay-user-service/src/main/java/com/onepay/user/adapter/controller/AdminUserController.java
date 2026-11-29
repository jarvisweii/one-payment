package com.onepay.user.adapter.controller;

import com.onepay.common.page.Page;
import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.user.adapter.converter.AdminUserDtoConverter;
import com.onepay.user.adapter.converter.AdminUserVoConverter;
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.app.AdminUserAppService;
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
 * 管理端用户控制器（adapter 接入适配层）：只做参数绑定 / 校验、Dto→Cmd 转换、
 * 调用 app 层与 Do→Vo 视图组装，不写业务规则。定位键为业务号 username（全局唯一）。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}，由 XXXAdminController 接收，
 * 应用服务位于 {@code app/}。</p>
 */
@Tag(name = "管理端用户")
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserAppService adminUserAppService;
    private final AdminUserDtoConverter dtoConverter;
    private final AdminUserVoConverter voConverter;

    /**
     * 分页查询管理端用户（管理端）。
     */
    @Operation(summary = "分页查询管理端用户")
    @GetMapping
    public PageResponse<AdminUserVo> page(@Valid AdminUserPageQueryDto request) {
        var result = adminUserAppService.page(dtoConverter.toQuery(request));
        var list = result.records().stream().map(voConverter::toVo).toList();
        return PageResponse.of(Page.of(request.getPage(), request.getSize(), result.total(), list));
    }

    /**
     * 新增管理端用户：status=1 启用，初始密码 BCrypt 哈希后存储；用户名与角色创建后不可变。
     */
    @Operation(summary = "新增管理端用户")
    @PostMapping
    public ApiResponse<AdminUserVo> create(@Valid @RequestBody AdminUserCreateReqDto request) {
        return ApiResponse.success(voConverter.toVo(adminUserAppService.create(dtoConverter.toCmd(request))));
    }

    /**
     * 编辑管理端用户基础信息（name / email / phone；username / role 不可变，status 不经此修改）。
     */
    @Operation(summary = "编辑管理端用户")
    @PutMapping("/{username}")
    public ApiResponse<AdminUserVo> update(@PathVariable(name = "username") String username,
                                           @Valid @RequestBody AdminUserUpdateReqDto request) {
        return ApiResponse.success(
                voConverter.toVo(adminUserAppService.update(dtoConverter.toCmd(request, username))));
    }

    /**
     * 启用 / 禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用（7003）。
     */
    @Operation(summary = "启用 / 禁用管理端用户")
    @PostMapping("/{username}/toggle-status")
    public ApiResponse<AdminUserVo> toggleStatus(@PathVariable(name = "username") String username) {
        return ApiResponse.success(voConverter.toVo(adminUserAppService.toggleStatus(username)));
    }

    /**
     * 重置密码：新密码 BCrypt 哈希后存储，无出参数据。
     */
    @Operation(summary = "重置管理端用户密码")
    @PostMapping("/{username}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable(name = "username") String username,
                                           @Valid @RequestBody AdminUserResetPasswordDto request) {
        adminUserAppService.resetPassword(dtoConverter.toCmd(request, username));
        return ApiResponse.success(null);
    }
}
