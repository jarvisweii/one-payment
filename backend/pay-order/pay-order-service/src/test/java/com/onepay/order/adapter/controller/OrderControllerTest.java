package com.onepay.order.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
import com.onepay.order.adapter.converter.OrderDtoConverterImpl;
import com.onepay.order.adapter.converter.OrderVoConverterImpl;
import com.onepay.order.app.OrderAppService;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * OrderController standalone MockMvc 测试（adapter 层）：
 * 参数绑定 / 校验 1001、Dto→Cmd 转换、Do→Vo 视图组装。
 * <p>app 层 mock 返回领域对象 Do；converter 用编译期生成的真实 Impl。</p>
 */
class OrderControllerTest {

    private OrderAppService orderAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderAppService = mock(OrderAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderAppService,
                new OrderDtoConverterImpl(), new OrderVoConverterImpl()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private OrderDo orderDo(String orderNo, int status) {
        return OrderDoFixture.restore(1L, orderNo, 202610251, "OUT-1", 1, 2,
                com.onepay.order.domain.enums.OrderStatus.fromCode(status), 100L, 0L, "CNY", "商品A",
                null, "", "", "", null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    // ==================== 创建 / 批量创建 ====================

    @Test
    void createShouldReturnCreatedOrder() throws Exception {
        when(orderAppService.create(any(OrderCreateCmd.class))).thenReturn(orderDo("P20260101000000000001", 0));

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

        var captor = ArgumentCaptor.forClass(OrderCreateCmd.class);
        verify(orderAppService).create(captor.capture());
        assertThat(captor.getValue().outTradeNo()).isEqualTo("OUT-1");
    }

    @Test
    void createShouldFail1001WhenAmountInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"merchantNo":202610251,"outTradeNo":"OUT-1","amount":0,
                                 "payChannel":1,"payType":2,"subject":"商品A"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verify(orderAppService, never()).create(any());
    }

    @Test
    void batchCreateShouldConvertAndAssembleResponse() throws Exception {
        when(orderAppService.createBatch(anyList())).thenReturn(List.of(
                orderDo("P20260101000000000001", 0),
                orderDo("P20260101000000000002", 0)));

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

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<OrderCreateCmd>> captor = ArgumentCaptor.forClass(List.class);
        verify(orderAppService).createBatch(captor.capture());
        assertThat(captor.getValue()).extracting(OrderCreateCmd::outTradeNo)
                .containsExactly("OUT-1", "OUT-2");
    }

    @Test
    void batchCreateShouldFail1001WhenOrdersEmpty() throws Exception {
        mockMvc.perform(post("/api/v1/orders/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orders\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verify(orderAppService, never()).createBatch(any());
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

        verify(orderAppService, never()).createBatch(any());
    }

    // ==================== 单查 ====================

    @Test
    void findByOrderNoShouldReturnOrderView() throws Exception {
        when(orderAppService.findByOrderNo("P20260101000000000001")).thenReturn(orderDo("P20260101000000000001", 0));

        mockMvc.perform(get("/api/v1/orders/P20260101000000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.orderNo").value("P20260101000000000001"))
                .andExpect(jsonPath("$.data.merchantNo").value(202610251))
                .andExpect(jsonPath("$.data.statusDesc").value("待支付"));
    }

    @Test
    void findByOrderNoShouldFail3001WhenAbsent() throws Exception {
        when(orderAppService.findByOrderNo("P20260101000000009999"))
                .thenThrow(new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));

        mockMvc.perform(get("/api/v1/orders/P20260101000000009999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(3001));
    }
}
