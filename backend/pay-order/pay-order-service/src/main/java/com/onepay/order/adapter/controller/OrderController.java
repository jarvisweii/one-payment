package com.onepay.order.adapter.controller;

import com.onepay.common.response.ApiResponse;
import com.onepay.order.adapter.dto.OrderBatchCreateReqDto;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.vo.OrderBatchCreateVo;
import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口（创建 + 查询单控制器）。
 * <p>2026-10-23 接口拆分把原统一入口按订单类型拆开；同日代付/退款整域删除后，
 * 本控制器即订单域唯一 HTTP 入口。2026-10-23 再次合并查询控制器与服务：
 * 原订单查询控制器的单查/分页端点并入本控制器，
 * 原统一查询服务（含实现与统一查询响应 DTO）的查询组合编排随纯订单口径退场
 * （不再有单号前缀路由与 "暂未提供" 分支），查询直接委托
 * {@link OrderService}，出参为订单域视图 {@link OrderQueryVo}。</p>
 * <p>2026-10-25 管理端接入：分页查询端点迁至 {@link OrderAdminController}
 * （管理端 URL 约定 {@code /api/v1/admin/XXX}），本控制器保留订单三类端点：
 * 创建、批量创建、按平台单号单查。</p>
 * <p>端点为订单三类：创建、批量创建、按平台单号单查。
 * 请求体为具体 {@link OrderCreateReqDto}，无多态反序列化，请求体不需要 orderType；
 * 分页亦无 orderType 参数——单表 {@code t_order} 结构上只存订单；
 * 分页查询已迁至管理端 {@link OrderAdminController}。</p>
 */
@Tag(name = "订单")
@Validated
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * 创建订单：返回统一扁平创建响应（订单类型固定为 1-订单）。
     */
    @Operation(summary = "创建订单")
    @PostMapping
    public ApiResponse<OrderCreateVo> create(@Valid @RequestBody OrderCreateReqDto request) {
        return ApiResponse.success(orderService.create(request));
    }

    /**
     * 批量创建订单（原子语义：任一单失败整批回滚）。
     */
    @Operation(summary = "批量创建订单（原子语义，任一单失败整批回滚）")
    @PostMapping("/batch")
    public ApiResponse<OrderBatchCreateVo> createBatch(@Valid @RequestBody OrderBatchCreateReqDto request) {
        return ApiResponse.success(orderService.createBatch(request));
    }

    /**
     * 按平台单号查询订单。
     * <p>纯订单口径：单号直接查订单表，不做前缀路由，也不存在 "T/R 暂未提供" 分支；
     * 单号不存在由 service 抛 3001。</p>
     */
    @Operation(summary = "按平台单号查询订单")
    @GetMapping("/{orderNo}")
    public ApiResponse<OrderQueryVo> findByOrderNo(
            @PathVariable(name = "orderNo") String orderNo) {
        return ApiResponse.success(orderService.findByOrderNo(orderNo));
    }

}
