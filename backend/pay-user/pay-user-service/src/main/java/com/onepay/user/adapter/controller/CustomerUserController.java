package com.onepay.user.adapter.controller;

import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.adapter.vo.CustomerUserVo;
import com.onepay.user.app.CustomerUserService;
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
 * 普通用户控制器：商户终端客户管理。与管理端用户（AdminUserController）完全独立。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}。</p>
 */
@Tag(name = "普通用户")
@RestController
@RequestMapping("/api/v1/admin/customer-users")
@RequiredArgsConstructor
public class CustomerUserController {

    private final CustomerUserService customerUserService;

    /**
     * 分页查询普通用户（管理端）。
     */
    @Operation(summary = "分页查询普通用户")
    @GetMapping
    public PageResponse<CustomerUserVo> page(@Valid CustomerUserPageQueryDto request) {
        return PageResponse.of(customerUserService.page(request));
    }

    /**
     * 新增普通用户：status=1 正常，user_no 由平台生成。
     */
    @Operation(summary = "新增普通用户")
    @PostMapping
    public ApiResponse<CustomerUserVo> create(@Valid @RequestBody CustomerUserCreateReqDto request) {
        return ApiResponse.success(customerUserService.create(request));
    }

    /**
     * 编辑普通用户基础信息（name/phone/email/remark；userNo/username/merchantNo 不可变）。
     */
    @Operation(summary = "编辑普通用户")
    @PutMapping("/{userNo}")
    public ApiResponse<CustomerUserVo> update(@PathVariable(name = "userNo") Integer userNo,
                                                   @Valid @RequestBody CustomerUserUpdateReqDto request) {
        return ApiResponse.success(customerUserService.update(userNo, request));
    }

    /**
     * 正常/冻结切换（1↔0）。
     */
    @Operation(summary = "正常/冻结普通用户")
    @PostMapping("/{userNo}/toggle-status")
    public ApiResponse<CustomerUserVo> toggleStatus(@PathVariable(name = "userNo") Integer userNo) {
        return ApiResponse.success(customerUserService.toggleStatus(userNo));
    }
}
