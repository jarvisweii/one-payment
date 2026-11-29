package com.onepay.order.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.GlobalExceptionHandler;
import com.onepay.order.common.enums.OrderErrorCode;
import com.onepay.order.common.enums.OrderType;
import com.onepay.order.dto.OrderBatchCreateReqDTO;
import com.onepay.order.dto.OrderBatchCreateRespDTO;
import com.onepay.order.dto.OrderCreateRespDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.service.OrderService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * OrderController standalone MockMvc 测试（2026-10-23 创建+查询单控制器）。
 * <p>覆盖创建/批量端点（请求体不含 orderType、参数校验 1001），
 * 以及由原查询控制器测试迁入的查询用例：单查 200、单查 3001。
 * 2026-10-25 分页用例迁至 {@link OrderAdminControllerTest}（管理端接入）。
 * 原 orderType / 单号前缀 / "暂未提供" 用例随统一查询口径一并删除。</p>
 */
class OrderControllerTest {

    private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ==================== 创建 / 批量创建 ====================

    @Test
    void createShouldReturnCreatedOrder() throws Exception {
        when(orderService.create(any()))
                .thenReturn(OrderCreateRespDTO.builder()
                        .orderType(OrderType.ORDER.getCode())
                        .orderNo("P20260101000000000001")
                        .outTradeNo("OUT-1").merchantNo(202610251).amount(100L)
                        .status(0).statusDesc("待支付")
                        .build());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"merchantNo":202610251,"outTradeNo":"OUT-1","amount":100,
                                 "payChannel":1,"payType":2,"subject":"商品A"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.orderType").value(1))
                .andExpect(jsonPath("$.data.orderNo").value("P20260101000000000001"))
                .andExpect(jsonPath("$.data.statusDesc").value("待支付"));

        var captor = ArgumentCaptor.forClass(com.onepay.order.dto.OrderCreateReqDTO.class);
        verify(orderService).create(captor.capture());
        assertThat(captor.getValue().getOutTradeNo()).isEqualTo("OUT-1");
    }

    @Test
    void createShouldFail1001WhenInheritedFieldInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"merchantNo":202610251,"outTradeNo":"OUT-1","amount":0,
                                 "payChannel":1,"payType":2,"subject":"商品A"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verify(orderService, never()).create(any());
    }

    @Test
    void batchCreateShouldSucceedWithoutOrderTypeOnElements() throws Exception {
        OrderBatchCreateRespDTO batch = OrderBatchCreateRespDTO.builder()
                .orders(List.of(
                        OrderCreateRespDTO.builder().orderType(1).orderNo("P20260101000000000001")
                                .outTradeNo("OUT-1").merchantNo(202610251).amount(100L)
                                .status(0).statusDesc("待支付").build(),
                        OrderCreateRespDTO.builder().orderType(1).orderNo("P20260101000000000002")
                                .outTradeNo("OUT-2").merchantNo(202610251).amount(200L)
                                .status(0).statusDesc("待支付").build()))
                .successCount(2)
                .build();
        when(orderService.createBatch(any())).thenReturn(batch);

        // 2026-10-23 定案：元素不再需要 orderType（基类已无该字段与多态注解）
        mockMvc.perform(post("/api/v1/orders/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orders":[
                                  {"merchantNo":202610251,"outTradeNo":"OUT-1","amount":100,"payChannel":1,"payType":2,"subject":"商品A"},
                                  {"merchantNo":202610251,"outTradeNo":"OUT-2","amount":200,"payChannel":1,"payType":2,"subject":"商品B"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successCount").value(2))
                .andExpect(jsonPath("$.data.orders.length()").value(2));

        var captor = ArgumentCaptor.forClass(OrderBatchCreateReqDTO.class);
        verify(orderService).createBatch(captor.capture());
        assertThat(captor.getValue().getOrders()).hasSize(2);
        assertThat(captor.getValue().getOrders().get(0).getOutTradeNo()).isEqualTo("OUT-1");
    }

    @Test
    void batchCreateShouldFail1001WhenOrdersEmpty() throws Exception {
        mockMvc.perform(post("/api/v1/orders/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orders\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verify(orderService, never()).createBatch(any());
    }

    @Test
    void batchCreateShouldFail1001WhenAnyElementInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/orders/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orders":[
                                  {"merchantNo":202610251,"outTradeNo":"OUT-1","amount":100,"payChannel":1,"payType":2,"subject":"商品A"},
                                  {"merchantNo":202610251,"outTradeNo":"OUT-2","amount":0,"payChannel":1,"payType":2,"subject":"商品B"}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verify(orderService, never()).createBatch(any());
    }

    // ==================== 单查 ====================

    @Test
    void findByOrderNoShouldReturnOrderView() throws Exception {
        when(orderService.findByOrderNo("P20260101000000000001"))
                .thenReturn(orderView(202610251));

        mockMvc.perform(get("/api/v1/orders/P20260101000000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.orderNo").value("P20260101000000000001"))
                .andExpect(jsonPath("$.data.merchantNo").value(202610251))
                .andExpect(jsonPath("$.data.statusDesc").value("待支付"));
    }

    @Test
    void findByOrderNoShouldFail3001WhenAbsent() throws Exception {
        when(orderService.findByOrderNo("P20260101000000009999"))
                .thenThrow(new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));

        mockMvc.perform(get("/api/v1/orders/P20260101000000009999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3001));
    }

    // ==================== 样例 ====================

    /**
     * 订单查询视图样例：20 个字段与 {@link OrderQueryRespDTO} 全参构造一一对应。
     */
    private OrderQueryRespDTO orderView(Integer merchantNo) {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        return new OrderQueryRespDTO("P20260101000000000001", "OUT-P", merchantNo, 1, 2, 0,
                "待支付", 100L, 0L, "CNY", "商品A", null,
                null, null, null, now.plusHours(2), null, null, now, now);
    }
}
