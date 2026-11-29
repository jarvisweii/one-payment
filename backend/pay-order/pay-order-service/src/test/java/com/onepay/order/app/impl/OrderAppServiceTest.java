package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.SystemException;
import com.onepay.order.app.model.OrderCreateCmd;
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
import org.springframework.dao.DuplicateKeyException;

/**
 * 订单应用服务测试（app 层；分表口径 2026-10-23）：单表 insert 语义、无换号重试、
 * 批量原子语义、出参为领域对象 Do。仓储 mock 交互均为领域模型。
 */
@ExtendWith(MockitoExtension.class)
class OrderAppServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderAppServiceImpl service;

    private OrderCreateCmd cmd(String outTradeNo) {
        return new OrderCreateCmd(202610251, outTradeNo, 1, 2, 100L, "测试商品",
                "https://notify.example.com", null, null);
    }

    /**
     * 单表 insert stub：save(order) 时主键回填（模拟 DB 自增回填）
     */
    private void stubSaveFillsId() {
        doAnswer(inv -> {
            OrderDo o = inv.getArgument(0);
            o.assignId(1L);
            return null;
        }).when(orderRepository).save(any(OrderDo.class));
    }

    private OrderDo savedOrder(int status) {
        return OrderDo.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "", "", "",
                null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    @Test
    void createShouldInsertSingleRowWithDefaultsAndGeneratedOrderNo() {
        stubSaveFillsId();

        OrderDo order = service.create(cmd("OUT-1"));

        ArgumentCaptor<OrderDo> captor = ArgumentCaptor.forClass(OrderDo.class);
        verify(orderRepository).save(captor.capture());
        OrderDo inserted = captor.getValue();
        assertThat(inserted.getOrderNo()).startsWith("P").hasSize(21).matches("P\\d{20}");
        // 单表直接承载域状态：WAIT_PAY → 0
        assertThat(inserted.getStatus().getCode()).isZero();
        assertThat(inserted.getCurrency()).isEqualTo("CNY");
        assertThat(inserted.getPayChannel()).isEqualTo(1);
        assertThat(inserted.getPayType()).isEqualTo(2);
        assertThat(inserted.getSubject()).isEqualTo("测试商品");
        assertThat(inserted.getRefundAmount()).isZero();
        assertThat(inserted.getId()).isEqualTo(1L);
        assertThat(order.getOrderNo()).isEqualTo(inserted.getOrderNo());
    }

    @Test
    void findByOrderNoShouldThrow3001WhenAbsent() {
        when(orderRepository.findByOrderNo("NOPE")).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> service.findByOrderNo("NOPE"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3001));
    }

    @Test
    void findByOrderNoShouldReturnDomainModel() {
        when(orderRepository.findByOrderNo("P20260101000000123456"))
                .thenReturn(java.util.Optional.of(savedOrder(0)));

        OrderDo order = service.findByOrderNo("P20260101000000123456");

        assertThat(order.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(order.getStatus().getCode()).isZero();
        assertThat(order.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void createShouldThrow3004WhenAmountOverLimit() {
        // 金额校验经领域工厂触发
        assertThatThrownBy(() -> service.create(new OrderCreateCmd(202610251, "OUT-1", 1, 2,
                OrderDo.MAX_AMOUNT + 1, "测试商品", "https://notify.example.com", null, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
        verify(orderRepository, never()).save(any(OrderDo.class));
    }

    @Test
    void createShouldThrow3004WhenIllegalPayChannel() {
        assertThatThrownBy(() -> service.create(new OrderCreateCmd(202610251, "OUT-1", 4, 2, 100L,
                "测试商品", "https://notify.example.com", null, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
        verify(orderRepository, never()).save(any(OrderDo.class));
    }

    @Test
    void createShouldThrowSystemErrorOnUniqueKeyConflictWithoutRetry() {
        // 对齐用户手改 save 口径：平台单号撞唯一键（uk_order_no）不做换号重试，
        // 第一次 insert 抛 DuplicateKeyException 后经 catch 直接抛 SystemException"订单号重复"
        doThrow(new DuplicateKeyException("order_no uk"))
                .when(orderRepository).save(any(OrderDo.class));

        assertThatThrownBy(() -> service.create(cmd("OUT-1")))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：单表 insert 仅调用一次
        verify(orderRepository, times(1)).save(any(OrderDo.class));
    }

    @Test
    void createShouldDefaultCurrencyAndBlankNotifyUrl() {
        stubSaveFillsId();
        OrderDo order = service.create(new OrderCreateCmd(202610251, "OUT-1", 1, 2, 100L,
                "测试商品", null, null, null));

        assertThat(order.getCurrency()).isEqualTo("CNY");
        assertThat(order.getNotifyUrl()).isEmpty();
        assertThat(order.getChannelOrderNo()).isEmpty();
        assertThat(order.getRefundAmount()).isZero();
    }

    @Test
    void createBatchShouldSaveAllAndReturnDomainModels() {
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), any()))
                .thenReturn(List.of());
        doAnswer(inv -> {
            List<OrderDo> list = inv.getArgument(0);
            list.forEach(o -> o.assignId(1L));
            return null;
        }).when(orderRepository).save(anyList());

        List<OrderDo> orders = service.createBatch(List.of(cmd("OUT-1"), cmd("OUT-2"), cmd("OUT-3")));

        assertThat(orders).hasSize(3);
        verify(orderRepository).save(anyList());
        // 每单平台单号独立生成，商户单号透传
        assertThat(orders).extracting(OrderDo::getOutTradeNo)
                .containsExactly("OUT-1", "OUT-2", "OUT-3");
        assertThat(orders).extracting(OrderDo::getOrderNo)
                .allSatisfy(no -> assertThat(no).startsWith("P").hasSize(21));
    }

    @Test
    void createBatchShouldRollbackWholeBatchWhenAnyOutTradeNoDuplicate() {
        // 第 2 单商户单号重复（exists 在查重阶段即命中，save 从未被调用）
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), any()))
                .thenReturn(List.of("OUT-2"));

        assertThatThrownBy(() -> service.createBatch(List.of(cmd("OUT-1"), cmd("OUT-2"), cmd("OUT-3"))))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3003))
                .hasMessageContaining("OUT-2");
        verify(orderRepository, never()).save(anyList());
    }

    @Test
    void createBatchShouldThrowSystemErrorOnUniqueKeyConflictWithoutRetry() {
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), any()))
                .thenReturn(List.of());
        doThrow(new DuplicateKeyException("order_no uk"))
                .when(orderRepository).save(anyList());

        assertThatThrownBy(() -> service.createBatch(List.of(cmd("OUT-1"), cmd("OUT-2"))))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：批量落库一次调用即失败（实现内第一单 insert 抛出）
        verify(orderRepository, times(1)).save(anyList());
    }

    @Test
    void createBatchShouldRejectEmptyOrders() {
        assertThatThrownBy(() -> service.createBatch(List.of()))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(1001));
        verify(orderRepository, never()).save(anyList());
    }

    // ==================== 分页 ====================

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
    }
}
