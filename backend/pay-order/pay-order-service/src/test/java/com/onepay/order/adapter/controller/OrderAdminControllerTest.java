package com.onepay.order.adapter.controller;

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
import com.onepay.order.adapter.converter.OrderDtoConverterImpl;
import com.onepay.order.adapter.converter.OrderVoConverterImpl;
import com.onepay.order.app.OrderAdminAppService;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * OrderAdminController standalone MockMvc 测试（adapter 层，2026-10-25 管理端接入）。
 * <p>覆盖 Dto→Query 转换、Do→Vo 视图组装、分页 size 越界 1001。
 * app 层 mock 返回领域对象 Do；converter 用编译期生成的真实 Impl。</p>
 */
class OrderAdminControllerTest {

    private OrderAdminAppService orderAdminAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderAdminAppService = mock(OrderAdminAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderAdminController(orderAdminAppService,
                new OrderDtoConverterImpl(), new OrderVoConverterImpl()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private OrderDo savedOrder(int status) {
        return OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "", "", "",
                null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    // ==================== 分页查询 ====================

    @Test
    void pageShouldPassParamsThroughWhenMerchantParamAbsent() throws Exception {
        when(orderAdminAppService.page(any(OrderPageQuery.class)))
                .thenReturn(com.onepay.common.page.PageResult.of(1, List.of(savedOrder(0))));

        mockMvc.perform(get("/api/v1/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].orderNo").value("P20260101000000123456"))
                .andExpect(jsonPath("$.list[0].merchantNo").value(202610251));

        ArgumentCaptor<OrderPageQuery> captor = ArgumentCaptor.forClass(OrderPageQuery.class);
        verify(orderAdminAppService).page(captor.capture());
        assertThat(captor.getValue().merchantNo()).isNull();
        assertThat(captor.getValue().status()).isNull();
        assertThat(captor.getValue().orderNo()).isNull();
        assertThat(captor.getValue().outTradeNo()).isNull();
        assertThat(captor.getValue().payChannel()).isNull();
        assertThat(captor.getValue().payType()).isNull();
        assertThat(captor.getValue().subject()).isNull();
        assertThat(captor.getValue().channelOrderNo()).isNull();
        assertThat(captor.getValue().createdAtFrom()).isNull();
        assertThat(captor.getValue().createdAtTo()).isNull();
    }

    @Test
    void pageWithFiltersShouldMapAllCommonFields() throws Exception {
        when(orderAdminAppService.page(any(OrderPageQuery.class)))
                .thenReturn(com.onepay.common.page.PageResult.of(1,
                        List.of(savedOrder(OrderStatus.PART_REFUNDED.getCode()))));

        mockMvc.perform(get("/api/v1/admin/orders")
                        .param("orderNo", "P20260101000000123456")
                        .param("merchantNo", "202610251")
                        .param("outTradeNo", "OUT-1")
                        .param("status", "6")
                        .param("payChannel", "1")
                        .param("payType", "2")
                        .param("subject", "测试商品")
                        .param("channelOrderNo", "CH-1")
                        .param("createdAtFrom", "2026-01-01 00:00:00")
                        .param("createdAtTo", "2026-01-31 23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].statusDesc").value("已部分退款"));

        ArgumentCaptor<OrderPageQuery> captor = ArgumentCaptor.forClass(OrderPageQuery.class);
        verify(orderAdminAppService).page(captor.capture());
        OrderPageQuery query = captor.getValue();
        // 6-已部分退款：同表 status 原样精确过滤，不做任何状态映射
        assertThat(query.status()).isEqualTo(OrderStatus.PART_REFUNDED.getCode());
        assertThat(query.orderNo()).isEqualTo("P20260101000000123456");
        assertThat(query.outTradeNo()).isEqualTo("OUT-1");
        assertThat(query.payChannel()).isEqualTo(1);
        assertThat(query.payType()).isEqualTo(2);
        assertThat(query.subject()).isEqualTo("测试商品");
        assertThat(query.channelOrderNo()).isEqualTo("CH-1");
        assertThat(query.createdAtFrom()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0, 0));
        assertThat(query.createdAtTo()).isEqualTo(LocalDateTime.of(2026, 1, 31, 23, 59, 59));
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(orderAdminAppService);
    }
}
