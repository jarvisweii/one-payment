package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 订单管理端应用服务测试（app 层；分表口径 2026-10-23）：
 * 出参为领域对象 Do，仓储 mock 交互均为领域模型。
 * <p>app 与 domain 的 PageQuery 同名：app.model 用于方法签名，domain.repository
 * 在方法体内以全限定名构造。</p>
 */
@ExtendWith(MockitoExtension.class)
class OrderAdminAppServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderAdminAppServiceImpl service;

    private OrderDo savedOrder(int status) {
        return OrderDo.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "", "", "",
                null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }
    @Test
    void pageShouldDelegateFiltersToRepository() {
        when(orderRepository.page(anyLong(), anyLong(), any(com.onepay.order.domain.repository.OrderPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(savedOrder(0))));

        var result = service.page(new OrderPageQuery(2, 5,
                null, 202610251, null, null, null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getOrderNo()).isEqualTo("P20260101000000123456");
        ArgumentCaptor<com.onepay.order.domain.repository.OrderPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.order.domain.repository.OrderPageQuery.class);
        verify(orderRepository).page(eq(2L), eq(5L), captor.capture());
        assertThat(captor.getValue().merchantNo()).isEqualTo(202610251);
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
    void pageWithFiltersShouldMapAllCommonFields() {
        when(orderRepository.page(anyLong(), anyLong(), any(com.onepay.order.domain.repository.OrderPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(savedOrder(OrderStatus.PART_REFUNDED.getCode()))));

        var result = service.page(new OrderPageQuery(1, 10, "P20260101000000123456", 202610251, "OUT-1",
                OrderStatus.PART_REFUNDED.getCode(), 1, 2, "测试商品", "CH-1",
                LocalDateTime.of(2026, 1, 1, 0, 0, 0), LocalDateTime.of(2026, 1, 31, 23, 59, 59)));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getStatus().getDesc()).isEqualTo("已部分退款");

        ArgumentCaptor<com.onepay.order.domain.repository.OrderPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.order.domain.repository.OrderPageQuery.class);
        verify(orderRepository).page(anyLong(), anyLong(), captor.capture());
        com.onepay.order.domain.repository.OrderPageQuery query = captor.getValue();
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
}
