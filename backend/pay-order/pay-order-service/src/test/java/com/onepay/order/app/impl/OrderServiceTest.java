package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.SystemException;
import com.onepay.order.adapter.dto.OrderBatchCreateReqDto;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.vo.OrderBatchCreateVo;
import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.converter.OrderVoConverter;
import com.onepay.order.app.converter.OrderVoConverterImpl;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.enums.OrderType;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/**
 * 订单服务测试（app 层；分表口径 2026-10-23）：单表 insert 语义、无换号重试、
 * 批量原子语义、查询出参为领域模型组装。仓储 mock 交互均为领域模型。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private OrderVoConverter dtoConverter = new OrderVoConverterImpl();

    @Captor
    private ArgumentCaptor<List<OrderDo>> orderListCaptor;

    @InjectMocks
    private OrderServiceImpl service;

    private OrderCreateReqDto request() {
        return OrderCreateReqDto.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .notifyUrl("https://notify.example.com")
                .build();
    }

    /**
     * 构造 N 单批量请求，商户单号依次 OUT-1..OUT-N
     */
    private OrderBatchCreateReqDto batchRequest(int n) {
        List<OrderCreateReqDto> orders = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            orders.add(OrderCreateReqDto.builder()
                    .merchantNo(202610251).outTradeNo("OUT-" + i).amount(100L)
                    .payChannel(1).payType(2).subject("测试商品")
                    .build());
        }
        return new OrderBatchCreateReqDto(orders);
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

    private OrderDo savedOrder() {
        return OrderDo.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.WAIT_PAY, 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "", "", "",
                null, null, null, LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    @Test
    void createShouldInsertSingleRowWithDefaultsAndGeneratedOrderNo() {
        stubSaveFillsId();

        OrderCreateVo resp = service.create(request());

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

        assertThat(resp.getOrderType()).isEqualTo(OrderType.ORDER.getCode());
        assertThat(resp.getOrderNo()).isEqualTo(inserted.getOrderNo());
        assertThat(resp.getStatus()).isZero();
        assertThat(resp.getStatusDesc()).isEqualTo("待支付");
    }

    @Test
    void findByOrderNoShouldThrow3001WhenAbsent() {
        when(orderRepository.findByOrderNo("NOPE")).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> service.findByOrderNo("NOPE"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3001));
    }

    @Test
    void findByOrderNoShouldMapSingleOrder() {
        when(orderRepository.findByOrderNo("P20260101000000123456"))
                .thenReturn(java.util.Optional.of(savedOrder()));

        OrderQueryVo resp = service.findByOrderNo("P20260101000000123456");

        assertThat(resp.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(resp.getStatus()).isZero();
        assertThat(resp.getStatusDesc()).isEqualTo("待支付");
        assertThat(resp.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void createShouldThrow3004WhenAmountOverLimit() {
        // 金额校验经领域工厂触发
        assertThatThrownBy(() -> service.create(OrderCreateReqDto.builder()
                        .merchantNo(202610251).outTradeNo("OUT-1").amount(OrderDo.MAX_AMOUNT + 1)
                        .payChannel(1).payType(2).subject("测试商品").build()))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
        verify(orderRepository, never()).save(any(OrderDo.class));
    }

    @Test
    void createShouldThrow3004WhenIllegalPayChannel() {
        assertThatThrownBy(() -> service.create(OrderCreateReqDto.builder()
                        .merchantNo(202610251).outTradeNo("OUT-1").amount(100L)
                        .payChannel(4).payType(2).subject("测试商品").build()))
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

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：单表 insert 仅调用一次
        verify(orderRepository, times(1)).save(any(OrderDo.class));
    }

    @Test
    void createShouldDefaultCurrencyAndBlankNotifyUrl() {
        stubSaveFillsId();
        service.create(OrderCreateReqDto.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .build());

        ArgumentCaptor<OrderDo> captor = ArgumentCaptor.forClass(OrderDo.class);
        verify(orderRepository).save(captor.capture());
        OrderDo inserted = captor.getValue();
        assertThat(inserted.getCurrency()).isEqualTo("CNY");
        assertThat(inserted.getNotifyUrl()).isEmpty();
        assertThat(inserted.getChannelOrderNo()).isEmpty();
        assertThat(inserted.getRefundAmount()).isZero();
    }

    @Test
    void createBatchShouldSaveAllAndReturnSuccessCount() {
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), any()))
                .thenReturn(List.of());
        doAnswer(inv -> {
            List<OrderDo> list = inv.getArgument(0);
            list.forEach(o -> o.assignId(1L));
            return null;
        }).when(orderRepository).save(anyList());

        OrderBatchCreateVo resp = service.createBatch(batchRequest(3));

        assertThat(resp.getSuccessCount()).isEqualTo(3);
        assertThat(resp.getOrders()).hasSize(3);
        verify(orderRepository).save(orderListCaptor.capture());
        // 每单平台单号独立生成，商户单号透传
        assertThat(orderListCaptor.getValue()).extracting(OrderDo::getOutTradeNo)
                .containsExactly("OUT-1", "OUT-2", "OUT-3");
        assertThat(orderListCaptor.getValue()).extracting(OrderDo::getOrderNo)
                .allSatisfy(no -> assertThat(no).startsWith("P").hasSize(21));
        assertThat(resp.getOrders()).extracting(OrderCreateVo::getOrderNo)
                .containsExactlyElementsOf(orderListCaptor.getValue().stream()
                        .map(OrderDo::getOrderNo).toList());
    }

    @Test
    void createBatchShouldRollbackWholeBatchWhenAnyOutTradeNoDuplicate() {
        // 第 2 单商户单号重复（exists 在查重阶段即命中，save 从未被调用）
        when(orderRepository.existsAnyByMerchantNoAndOutTradeNos(any(), any()))
                .thenReturn(List.of("OUT-2"));

        assertThatThrownBy(() -> service.createBatch(batchRequest(3)))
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

        assertThatThrownBy(() -> service.createBatch(batchRequest(2)))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：批量落库一次调用即失败（实现内第一单 insert 抛出）
        verify(orderRepository, times(1)).save(anyList());
    }

    @Test
    void createBatchShouldRejectEmptyOrders() {
        assertThatThrownBy(() -> service.createBatch(new OrderBatchCreateReqDto(List.of())))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(1001));
        verify(orderRepository, never()).save(anyList());
    }
}
