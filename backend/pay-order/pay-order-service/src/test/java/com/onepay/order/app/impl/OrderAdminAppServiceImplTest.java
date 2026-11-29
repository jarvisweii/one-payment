package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.page.PageResult;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.service.OrderService;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 订单管理端应用服务测试（app 层）：验证对领域服务的委托与 Query 映射。
 */
@ExtendWith(MockitoExtension.class)
class OrderAdminAppServiceImplTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderAdminAppServiceImpl service;

    private OrderDo savedOrder(int status) {
        return OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.order.domain.repository.OrderPageQuery(
                null, 202610251, null, null, null, null, null, null, null, null);
        when(orderService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(savedOrder(0))));

        var result = service.page(new OrderPageQuery(2, 5,
                null, 202610251, null, null, null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getOrderNo()).isEqualTo("P20260101000000123456");
        verify(orderService).page(2, 5, domainQuery);
    }

    @Test
    void pageWithFiltersShouldMapAllCommonFields() {
        var domainQuery = new com.onepay.order.domain.repository.OrderPageQuery(
                "P20260101000000123456", 202610251, "OUT-1",
                OrderStatus.PART_REFUNDED.getCode(), 1, 2, "测试商品", "CH-1",
                java.time.LocalDateTime.of(2026, 1, 1, 0, 0, 0),
                java.time.LocalDateTime.of(2026, 1, 31, 23, 59, 59));
        when(orderService.page(1, 10, domainQuery))
                .thenReturn(PageResult.of(1, List.of(savedOrder(OrderStatus.PART_REFUNDED.getCode()))));

        var result = service.page(new OrderPageQuery(1, 10, "P20260101000000123456", 202610251, "OUT-1",
                OrderStatus.PART_REFUNDED.getCode(), 1, 2, "测试商品", "CH-1",
                java.time.LocalDateTime.of(2026, 1, 1, 0, 0, 0),
                java.time.LocalDateTime.of(2026, 1, 31, 23, 59, 59)));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getStatus().getDesc()).isEqualTo("已部分退款");
        verify(orderService).page(1, 10, domainQuery);
    }
}
