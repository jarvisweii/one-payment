package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.SystemException;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import com.onepay.order.domain.service.OrderService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 订单应用服务测试（app 层）：验证 Cmd→领域工厂组装与对领域服务的委托。
 * 业务实现（查重、撞键口径、批量拒绝）由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class OrderAppServiceTest {

    @Mock
    private OrderService orderService;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderAppServiceImpl service;

    private OrderCreateCmd cmd(String outTradeNo) {
        return new OrderCreateCmd(202610251, outTradeNo, 1, 2, 100L, "测试商品",
                null, null, null);
    }

    private OrderDo savedOrder(int status) {
        return OrderDo.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null,
                java.time.LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    @Test
    void createShouldAssembleViaDomainFactoryAndDelegate() {
        when(orderService.create(any(OrderDo.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDo order = service.create(cmd("OUT-1"));

        // 组装发生在 app 层：默认值（CNY / 空串）与 P 单号由领域工厂承载
        assertThat(order.getOrderNo()).startsWith("P").hasSize(21).matches("P\\d{20}");
        assertThat(order.getStatus().getCode()).isZero();
        assertThat(order.getCurrency()).isEqualTo("CNY");
        assertThat(order.getNotifyUrl()).isEmpty();
        assertThat(order.getRefundAmount()).isZero();
        verify(orderService).create(any(OrderDo.class));
    }

    @Test
    void createShouldPropagateSystemExceptionFromDomainService() {
        when(orderService.create(any(OrderDo.class)))
                .thenThrow(new SystemException(com.onepay.common.exception.CommonErrorCode.SYSTEM_ERROR, "订单号重复"));

        assertThatThrownBy(() -> service.create(cmd("OUT-1")))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
    }

    @Test
    void createBatchShouldAssembleEachElementAndDelegate() {
        when(orderService.createBatch(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<OrderDo> orders = service.createBatch(List.of(cmd("OUT-1"), cmd("OUT-2")));

        assertThat(orders).extracting(OrderDo::getOutTradeNo)
                .containsExactly("OUT-1", "OUT-2");
        assertThat(orders).extracting(OrderDo::getOrderNo)
                .allSatisfy(no -> assertThat(no).startsWith("P").hasSize(21));
        verify(orderService).createBatch(anyList());
    }

    @Test
    void findByOrderNoShouldDelegateToDomainService() {
        when(orderService.findByOrderNo("P20260101000000123456")).thenReturn(savedOrder(0));

        OrderDo order = service.findByOrderNo("P20260101000000123456");

        assertThat(order.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(order.getCreatedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 1, 1, 0, 0));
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
}
