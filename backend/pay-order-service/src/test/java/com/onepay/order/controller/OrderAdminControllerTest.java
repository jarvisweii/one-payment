package com.onepay.order.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onepay.common.exception.GlobalExceptionHandler;
import com.onepay.common.page.Page;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.service.OrderAdminService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * OrderAdminController standalone MockMvc 测试（2026-10-25 管理端接入）。
 * <p>覆盖由 OrderControllerTest 迁入的分页用例：
 * 分页默认、显式商户与状态、分页 size 越界 1001。</p>
 */
class OrderAdminControllerTest {

    private OrderAdminService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderAdminService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderAdminController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ==================== 分页查询 ====================

    @Test
    void pageShouldPassParamsThroughWhenMerchantParamAbsent() throws Exception {
        when(orderService.page(any(OrderPageQueryReqDTO.class)))
                .thenReturn(Page.of(1, 10, 1L, List.of(orderView(202610251))));

        mockMvc.perform(get("/api/v1/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.totalPage").value(1))
                .andExpect(jsonPath("$.list[0].orderNo").value("P20260101000000000001"))
                .andExpect(jsonPath("$.list[0].merchantNo").value(202610251));

        ArgumentCaptor<OrderPageQueryReqDTO> captor = ArgumentCaptor.forClass(OrderPageQueryReqDTO.class);
        verify(orderService).page(captor.capture());
        assertThat(captor.getValue().getPage()).isEqualTo(1);
        assertThat(captor.getValue().getSize()).isEqualTo(10);
        assertThat(captor.getValue().getMerchantNo()).isNull();
        assertThat(captor.getValue().getStatus()).isNull();
    }

    @Test
    void pageShouldBindCommonFilterFieldsIntoRequestObject() throws Exception {
        when(orderService.page(any(OrderPageQueryReqDTO.class)))
                .thenReturn(Page.of(2, 5, 1L, List.of(orderView(202610251))));

        mockMvc.perform(get("/api/v1/admin/orders")
                        .param("page", "2")
                        .param("size", "5")
                        .param("orderNo", "P20260101000000000001")
                        .param("merchantNo", "202610251")
                        .param("outTradeNo", "OUT-1")
                        .param("status", "0")
                        .param("payChannel", "1")
                        .param("payType", "2")
                        .param("subject", "商品A")
                        .param("channelOrderNo", "CH-1")
                        .param("createdAtFrom", "2026-01-01 00:00:00")
                        .param("createdAtTo", "2026-01-31 23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        ArgumentCaptor<OrderPageQueryReqDTO> captor = ArgumentCaptor.forClass(OrderPageQueryReqDTO.class);
        verify(orderService).page(captor.capture());
        OrderPageQueryReqDTO bound = captor.getValue();
        assertThat(bound.getPage()).isEqualTo(2);
        assertThat(bound.getSize()).isEqualTo(5);
        assertThat(bound.getOrderNo()).isEqualTo("P20260101000000000001");
        assertThat(bound.getMerchantNo()).isEqualTo(202610251);
        assertThat(bound.getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(bound.getStatus()).isZero();
        assertThat(bound.getPayChannel()).isEqualTo(1);
        assertThat(bound.getPayType()).isEqualTo(2);
        assertThat(bound.getSubject()).isEqualTo("商品A");
        assertThat(bound.getChannelOrderNo()).isEqualTo("CH-1");
        assertThat(bound.getCreatedAtFrom()).isEqualTo("2026-01-01 00:00:00");
        assertThat(bound.getCreatedAtTo()).isEqualTo("2026-01-31 23:59:59");
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        verifyNoInteractions(orderService);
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
