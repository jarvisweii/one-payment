package com.onepay.order.adapter.controller;

import com.onepay.common.response.ApiResponse;
import com.onepay.order.adapter.converter.OrderDtoConverter;
import com.onepay.order.adapter.converter.OrderVoConverter;
import com.onepay.order.adapter.dto.OrderBatchCreateReqDto;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.vo.OrderBatchCreateVo;
import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.OrderAppService;
import com.onepay.order.domain.model.OrderDo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口（创建 + 查询单控制器，adapter 接入适配层）：只做参数绑定 / 校验、
 * Dto→Cmd 转换、调用 app 层与 Do→Vo 视图组装，不写业务规则。
 * <p>2026-10-23 接口拆分把原统一入口按订单类型拆开；同日代付 / 退款整域删除后，
 * 本控制器即订单域唯一商户侧 HTTP 入口。定位键为业务号 orderNo；
 * 分页查询已迁至管理端 {@link OrderAdminController}。</p>
 */
@Tag(name = "订单")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderAppService orderAppService;
    private final OrderDtoConverter dtoConverter;
    private final OrderVoConverter voConverter;

    /**
     * 创建订单：返回统一扁平创建响应（订单类型固定为 1-订单）。
     */
    @Operation(summary = "创建订单")
    @PostMapping
    public ApiResponse<OrderCreateVo> create(@Valid @RequestBody OrderCreateReqDto request) {
        OrderDo order = orderAppService.create(dtoConverter.toCmd(request));
        return ApiResponse.success(voConverter.toCreateVo(order));
    }

    /**
     * 批量创建订单（原子语义：任一单失败整批回滚）。
     */
    @Operation(summary = "批量创建订单（原子语义，任一单失败整批回滚）")
    @PostMapping("/batch")
    public ApiResponse<OrderBatchCreateVo> createBatch(@Valid @RequestBody OrderBatchCreateReqDto request) {
        List<OrderDo> orders = orderAppService.createBatch(
                request.getOrders().stream().map(dtoConverter::toCmd).toList());
        return ApiResponse.success(OrderBatchCreateVo.builder()
                .orders(orders.stream().map(voConverter::toCreateVo).toList())
                .successCount(orders.size())
                .build());
    }

    /**
     * 按平台订单号查询订单。
     */
    @Operation(summary = "按平台单号查询订单")
    @GetMapping("/{orderNo}")
    public ApiResponse<OrderQueryVo> findByOrderNo(@PathVariable(name = "orderNo") String orderNo) {
        return ApiResponse.success(voConverter.toQueryVo(orderAppService.findByOrderNo(orderNo)));
    }
}
