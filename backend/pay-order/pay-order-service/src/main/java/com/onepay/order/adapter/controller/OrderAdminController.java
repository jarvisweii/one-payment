package com.onepay.order.adapter.controller;

import com.onepay.common.page.Page;
import com.onepay.common.response.PageResponse;
import com.onepay.order.adapter.converter.OrderDtoConverter;
import com.onepay.order.adapter.converter.OrderVoConverter;
import com.onepay.order.adapter.dto.OrderPageQueryDto;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.OrderAdminAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单管理端控制器（adapter 接入适配层）：只做参数绑定 / 校验、Dto→Query 转换、
 * 调用 app 层与 Do→Vo 视图组装，不写业务规则。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}。</p>
 */
@Tag(name = "订单管理")
@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class OrderAdminController {

    private final OrderAdminAppService orderAdminAppService;
    private final OrderDtoConverter dtoConverter;
    private final OrderVoConverter voConverter;

    /**
     * 分页查询订单（管理端，单表口径，创建时间倒序）。
     */
    @Operation(summary = "分页查询订单")
    @GetMapping
    public PageResponse<OrderQueryVo> page(@Valid OrderPageQueryDto request) {
        var result = orderAdminAppService.page(dtoConverter.toQuery(request));
        var list = result.records().stream().map(voConverter::toQuerySimpleVo).toList();
        return PageResponse.of(Page.of(request.getPage(), request.getSize(), result.total(), list));
    }
}
