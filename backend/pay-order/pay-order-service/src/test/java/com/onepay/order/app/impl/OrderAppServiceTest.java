package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.exception.SystemException;
import com.onepay.common.page.PageResult;
import com.onepay.order.app.converter.OrderCmdConverter;
import com.onepay.order.app.converter.OrderCmdConverterImpl;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.service.OrderService;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 订单应用服务测试（app 层）：验证 Cmd → Do 转换（converter）与领域服务委托。
 * 业务规则（校验 / 单号 / 默认值 / 查重）由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class OrderAppServiceTest {

    @Mock
    private OrderService orderService;

    /**
     * converter 为纯映射逻辑，用真实实例（Spy）而非 Mock
     */
    @Spy
    private OrderCmdConverter cmdConverter = new OrderCmdConverterImpl();

    @InjectMocks
    private OrderAppServiceImpl service;

    private OrderCreateCmd cmd(String outTradeNo) {
        return new OrderCreateCmd(202610251, outTradeNo, 1, 2, 100L, "测试商品",
                null, null, null);
    }

    private OrderDo stored() {
        return OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.WAIT_PAY, 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    // ==================== create / createBatch ====================

    @Test
    void createShouldConvertCmdAndDelegate() {
        when(orderService.create(any(OrderDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(cmd("OUT-1"));

        ArgumentCaptor<OrderDo> captor = ArgumentCaptor.forClass(OrderDo.class);
        verify(orderService).create(captor.capture());
        OrderDo draft = captor.getValue();
        assertThat(draft.getMerchantNo()).isEqualTo(202610251);
        assertThat(draft.getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(draft.getAmount()).isEqualTo(100L);
        assertThat(draft.getPayChannel()).isEqualTo(1);
        // 单号、状态与默认值由领域服务赋值
        assertThat(draft.getOrderNo()).isNull();
        assertThat(draft.getStatus()).isNull();
        assertThat(draft.getCurrency()).isNull();
    }

    @Test
    void createShouldPropagateSystemExceptionFromDomainService() {
        when(orderService.create(any(OrderDo.class)))
                .thenThrow(new SystemException(CommonErrorCode.SYSTEM_ERROR, "订单号重复"));

        assertThatThrownBy(() -> service.create(cmd("OUT-1")))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
    }

    @Test
    void createBatchShouldConvertEachElementAndDelegate() {
        when(orderService.createBatch(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<OrderDo> orders = service.createBatch(List.of(cmd("OUT-1"), cmd("OUT-2")));

        assertThat(orders).extracting(OrderDo::getOutTradeNo)
                .containsExactly("OUT-1", "OUT-2");
        assertThat(orders).allSatisfy(o -> assertThat(o.getOrderNo()).isNull());
        verify(orderService).createBatch(anyList());
    }

    // ==================== find / page ====================

    @Test
    void findByOrderNoShouldDelegateToDomainService() {
        when(orderService.findByOrderNo("P20260101000000123456")).thenReturn(stored());

        OrderDo order = service.findByOrderNo("P20260101000000123456");

        assertThat(order.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(order.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.order.domain.repository.OrderPageQuery(
                null, 202610251, null, null, null, null, null, null, null, null);
        when(orderService.page(2, 5, domainQuery)).thenReturn(PageResult.of(1, List.of(stored())));

        var result = service.page(new OrderPageQuery(2, 5,
                null, 202610251, null, null, null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(1);
        verify(orderService).page(2, 5, domainQuery);
    }
}
