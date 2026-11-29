package com.onepay.order.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.SystemException;
import com.onepay.common.page.PageResult;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/**
 * 订单领域服务测试：mock 仓储，覆盖查重（3003）、撞键口径（SystemException、无重试）、
 * 批量拒绝与查询 3001。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderServiceImpl service;

    private OrderDo order(String outTradeNo) {
        return OrderDoFixture.restore(null, "P20260101000000123450", 202610251, outTradeNo, 1, 2,
                OrderStatus.WAIT_PAY, 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null, null, null);
    }

    @Test
    void createShouldThrow3003WhenOutTradeNoExists() {
        when(orderRepository.existsByMerchantNoAndOutTradeNo(202610251, "OUT-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(order("OUT-1")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3003))
                .hasMessageContaining("OUT-1");
        verify(orderRepository, never()).save(any(OrderDo.class));
    }

    @Test
    void createShouldThrowSystemErrorOnUniqueKeyConflictWithoutRetry() {
        when(orderRepository.existsByMerchantNoAndOutTradeNo(202610251, "OUT-1")).thenReturn(false);
        doThrow(new DuplicateKeyException("order_no uk")).when(orderRepository).save(any(OrderDo.class));

        assertThatThrownBy(() -> service.create(order("OUT-1")))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        verify(orderRepository, times(1)).save(any(OrderDo.class));
    }

    @Test
    void createShouldSaveAndReturnSameDomainObject() {
        when(orderRepository.existsByMerchantNoAndOutTradeNo(202610251, "OUT-1")).thenReturn(false);
        OrderDo candidate = order("OUT-1");

        OrderDo result = service.create(candidate);

        assertThat(result).isSameAs(candidate);
        verify(orderRepository).save(candidate);
    }

    @Test
    void createBatchShouldRejectWhenAnyOutTradeNoExists() {
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), anyList()))
                .thenReturn(List.of("OUT-2"));

        assertThatThrownBy(() -> service.createBatch(List.of(order("OUT-1"), order("OUT-2"))))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3003))
                .hasMessageContaining("OUT-2");
        verify(orderRepository, never()).save(anyList());
    }

    @Test
    void createBatchShouldThrowSystemErrorOnUniqueKeyConflict() {
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), anyList())).thenReturn(List.of());
        doThrow(new DuplicateKeyException("order_no uk")).when(orderRepository).save(anyList());

        assertThatThrownBy(() -> service.createBatch(List.of(order("OUT-1"), order("OUT-2"))))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        verify(orderRepository, times(1)).save(anyList());
    }

    @Test
    void findByOrderNoShouldThrow3001WhenAbsent() {
        when(orderRepository.findByOrderNo("NOPE")).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> service.findByOrderNo("NOPE"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3001));
    }

    @Test
    void pageShouldDelegateToRepository() {
        OrderDo saved = OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.WAIT_PAY, 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
        when(orderRepository.page(anyLong(), anyLong(), any(com.onepay.order.domain.repository.OrderPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(saved)));

        var result = service.page(2, 5,
                new com.onepay.order.domain.repository.OrderPageQuery(
                        null, 202610251, null, null, null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getOrderNo()).isEqualTo("P20260101000000123456");
    }
}
