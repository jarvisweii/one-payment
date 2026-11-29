package com.onepay.user.adapter.controller;

import com.onepay.common.page.Page;
import com.onepay.common.response.ApiResponse;
import com.onepay.common.response.PageResponse;
import com.onepay.user.adapter.converter.CustomerUserDtoConverter;
import com.onepay.user.adapter.converter.CustomerUserVoConverter;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.adapter.vo.CustomerUserVo;
import com.onepay.user.app.CustomerUserAppService;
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
 * 普通用户控制器（adapter 接入适配层）：只做参数绑定 / 校验、Dto→Cmd 转换、
 * 调用 app 层与 Do→Vo 视图组装，不写业务规则。定位键为业务号 userNo（全局唯一）。
 * <p>与管理端用户（AdminUserController）完全独立。
 * 管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}。</p>
 */
@Tag(name = "普通用户")
@RestController
@RequestMapping("/api/v1/admin/customer-users")
@RequiredArgsConstructor
public class CustomerUserController {

    private final CustomerUserAppService customerUserAppService;
    private final CustomerUserDtoConverter dtoConverter;
    private final CustomerUserVoConverter voConverter;

    /**
     * 分页查询普通用户。
     */
    @Operation(summary = "分页查询普通用户")
    @GetMapping
    public PageResponse<CustomerUserVo> page(@Valid CustomerUserPageQueryDto request) {
        var result = customerUserAppService.page(dtoConverter.toQuery(request));
        var list = result.records().stream().map(voConverter::toVo).toList();
        return PageResponse.of(Page.of(request.getPage(), request.getSize(), result.total(), list));
    }

    /**
     * 新增普通用户：status=1 正常，user_no 由平台生成。
     */
    @Operation(summary = "新增普通用户")
    @PostMapping
    public ApiResponse<CustomerUserVo> create(@Valid @RequestBody CustomerUserCreateReqDto request) {
        return ApiResponse.success(
                voConverter.toVo(customerUserAppService.create(dtoConverter.toCmd(request))));
    }

    /**
     * 编辑普通用户基础信息（name / phone / email / remark；userNo / username / merchantNo 不可经此修改）。
     */
    @Operation(summary = "编辑普通用户")
    @PutMapping("/{userNo}")
    public ApiResponse<CustomerUserVo> update(@PathVariable(name = "userNo") Integer userNo,
                                              @Valid @RequestBody CustomerUserUpdateReqDto request) {
        return ApiResponse.success(
                voConverter.toVo(customerUserAppService.update(dtoConverter.toCmd(request, userNo))));
    }

    /**
     * 正常 / 冻结切换（1↔0）。
     */
    @Operation(summary = "启用 / 冻结普通用户")
    @PostMapping("/{userNo}/toggle-status")
    public ApiResponse<CustomerUserVo> toggleStatus(@PathVariable(name = "userNo") Integer userNo) {
        return ApiResponse.success(voConverter.toVo(customerUserAppService.toggleStatus(userNo)));
    }
}
