package com.onepay.order.controller;

import com.onepay.common.response.PageResponse;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.service.OrderAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单管理端控制器。
 * <p>管理端 URL 约定：统一为 {@code /api/v1/admin/XXX}，后续管理端请求
 * 一律由各域的 XXXAdminController 接收。本控制器当前仅承载查询/运营类端点，
 * 创建类端点仍留在 {@link OrderController}。</p>
 */
@Tag(name = "订单管理")
@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class OrderAdminController {

    private final OrderAdminService orderAdminService;

    /**
     * 分页查询订单（管理端）。
     * <p>入参 {@link OrderPageQueryReqDTO} 与原 {@code /api/v1/orders} 分页端点一致；
     * 出参 {@link PageResponse}，内容为订单域视图 {@link OrderQueryRespDTO}。</p>
     */
    @Operation(summary = "分页查询订单")
    @GetMapping
    public PageResponse<OrderQueryRespDTO> page(@Valid OrderPageQueryReqDTO request) {
        return PageResponse.of(orderAdminService.page(request));
    }

}
