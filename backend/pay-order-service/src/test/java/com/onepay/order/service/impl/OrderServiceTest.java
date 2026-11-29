package com.onepay.order.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.SystemException;
import com.onepay.order.common.enums.OrderStatus;
import com.onepay.order.common.enums.OrderType;
import com.onepay.order.converter.OrderDtoConverter;
import com.onepay.order.converter.OrderDtoConverterImpl;
import com.onepay.order.converter.OrderEntityConverter;
import com.onepay.order.converter.OrderEntityConverterImpl;
import com.onepay.order.dto.OrderBatchCreateReqDTO;
import com.onepay.order.dto.OrderBatchCreateRespDTO;
import com.onepay.order.dto.OrderCreateReqDTO;
import com.onepay.order.dto.OrderCreateRespDTO;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.persistence.repository.OrderPageQuery;
import com.onepay.order.persistence.repository.OrderRepository;
import com.onepay.order.service.domain.Order;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/**
 * 订单服务测试（分表口径 2026-10-23）：单表 insert 语义、无换号重试、
 * 状态推进单表回写、单表分页参数下传。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private OrderEntityConverter entityConverter = new OrderEntityConverterImpl();

    @Spy
    private OrderDtoConverter dtoConverter = new OrderDtoConverterImpl();

    @InjectMocks
    private OrderServiceImpl service;

    private OrderCreateReqDTO request() {
        return OrderCreateReqDTO.builder()
                .merchantId(1L).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .notifyUrl("https://notify.example.com")
                .build();
    }

    /**
     * 构造 N 单批量请求，商户单号依次 OUT-1..OUT-N
     */
    private OrderBatchCreateReqDTO batchRequest(int n) {
        List<OrderCreateReqDTO> orders = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            orders.add(OrderCreateReqDTO.builder()
                    .merchantId(1L).outTradeNo("OUT-" + i).amount(100L)
                    .payChannel(1).payType(2).subject("测试商品")
                    .build());
        }
        return new OrderBatchCreateReqDTO(orders);
    }

    /**
     * 单表 insert stub：save(entity) 时主键回填（模拟 DB 自增回填）
     */
    private void stubSaveFillsId() {
        doAnswer(inv -> {
            OrderEntity e = inv.getArgument(0);
            e.setId(1L);
            return null;
        }).when(orderRepository).save(any(OrderEntity.class));
    }

    private OrderEntity savedEntity() {
        OrderEntity e = new OrderEntity();
        e.setId(1L);
        e.setOrderNo("P20260101000000123456");
        e.setMerchantId(1L);
        e.setOutTradeNo("OUT-1");
        e.setStatus(0);
        e.setAmount(100L);
        e.setCurrency("CNY");
        e.setPayChannel(1);
        e.setPayType(2);
        e.setSubject("测试商品");
        e.setChannelOrderNo("");
        e.setErrCode("");
        e.setErrMsg("");
        e.setRefundAmount(0L);
        e.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        return e;
    }

    @Test
    void createShouldInsertSingleRowWithDefaultsAndGeneratedOrderNo() {
        stubSaveFillsId();

        OrderCreateRespDTO resp = service.create(request());

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());
        OrderEntity inserted = captor.getValue();
        assertThat(inserted.getOrderNo()).startsWith("P").hasSize(21).matches("P\\d{20}");
        // 单表直接承载域状态：WAIT_PAY → 0
        assertThat(inserted.getStatus()).isZero();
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
    void findByOrderNoShouldMapSingleEntity() {
        when(orderRepository.findByOrderNo("P20260101000000123456"))
                .thenReturn(java.util.Optional.of(savedEntity()));

        OrderQueryRespDTO resp = service.findByOrderNo("P20260101000000123456");

        assertThat(resp.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(resp.getStatus()).isZero();
        assertThat(resp.getStatusDesc()).isEqualTo("待支付");
    }

    @Test
    void createShouldThrow3004WhenAmountOverLimit() {
        // 金额校验经领域工厂触发
        assertThatThrownBy(() -> service.create(OrderCreateReqDTO.builder()
                        .merchantId(1L).outTradeNo("OUT-1").amount(Order.MAX_AMOUNT + 1)
                        .payChannel(1).payType(2).subject("测试商品").build()))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
        verify(orderRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    void createShouldThrow3004WhenIllegalPayChannel() {
        assertThatThrownBy(() -> service.create(OrderCreateReqDTO.builder()
                        .merchantId(1L).outTradeNo("OUT-1").amount(100L)
                        .payChannel(4).payType(2).subject("测试商品").build()))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
        verify(orderRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    void createShouldThrowSystemErrorOnUniqueKeyConflictWithoutRetry() {
        // 对齐用户手改 save 口径：平台单号撞唯一键（uk_order_no）不做换号重试，
        // 第一次 insert 抛 DuplicateKeyException 后经 catch 直接抛 SystemException"订单号重复"
        doThrow(new DuplicateKeyException("order_no uk"))
                .when(orderRepository).save(any(OrderEntity.class));

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：单表 insert 仅调用一次
        verify(orderRepository, times(1)).save(any(OrderEntity.class));
    }

    @Test
    void createShouldDefaultCurrencyAndBlankNotifyUrl() {
        stubSaveFillsId();
        service.create(OrderCreateReqDTO.builder()
                .merchantId(1L).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .build());

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());
        OrderEntity inserted = captor.getValue();
        assertThat(inserted.getCurrency()).isEqualTo("CNY");
        assertThat(inserted.getNotifyUrl()).isEmpty();
        assertThat(inserted.getChannelOrderNo()).isEmpty();
        assertThat(inserted.getRefundAmount()).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void pageShouldDelegateFiltersToSingleTableQuery() {
        OrderEntity entity = savedEntity();
        Page<OrderEntity> mpPage = new Page<>(2, 5);
        mpPage.setRecords(List.of(entity));
        mpPage.setTotal(1);
        ArgumentCaptor<OrderPageQuery> queryCaptor = ArgumentCaptor.forClass(OrderPageQuery.class);
        when(orderRepository.page(anyLong(), anyLong(), any())).thenReturn(mpPage);

        OrderPageQueryReqDTO request = new OrderPageQueryReqDTO();
        request.setPage(2);
        request.setSize(5);
        request.setMerchantId(1L);

        com.onepay.common.page.Page<OrderQueryRespDTO> result = service.page(request);

        verify(orderRepository).page(eq(2L), eq(5L), queryCaptor.capture());
        OrderPageQuery query = queryCaptor.getValue();
        assertThat(query.merchantId()).isEqualTo(1L);
        assertThat(query.status()).isNull();
        assertThat(query.orderNo()).isNull();
        assertThat(query.outTradeNo()).isNull();
        assertThat(query.payChannel()).isNull();
        assertThat(query.payType()).isNull();
        assertThat(query.subject()).isNull();
        assertThat(query.channelOrderNo()).isNull();
        assertThat(query.createdAtFrom()).isNull();
        assertThat(query.createdAtTo()).isNull();

        assertThat(result.getPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(5);
        assertThat(result.getTotalPage()).isEqualTo(1);
        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(result.getList().get(0).getStatusDesc()).isEqualTo("待支付");
    }

    @Test
    @SuppressWarnings("unchecked")
    void pageWithFiltersShouldMapAllCommonFields() {
        OrderEntity entity = savedEntity();
        entity.setStatus(OrderStatus.PART_REFUNDED.getCode());
        Page<OrderEntity> mpPage = new Page<>(1, 10);
        mpPage.setRecords(List.of(entity));
        mpPage.setTotal(1);
        ArgumentCaptor<OrderPageQuery> queryCaptor = ArgumentCaptor.forClass(OrderPageQuery.class);
        when(orderRepository.page(anyLong(), anyLong(), any())).thenReturn(mpPage);

        OrderPageQueryReqDTO request = new OrderPageQueryReqDTO();
        request.setOrderNo("P20260101000000123456");
        request.setMerchantId(1L);
        request.setOutTradeNo("OUT-1");
        request.setStatus(OrderStatus.PART_REFUNDED.getCode());
        request.setPayChannel(1);
        request.setPayType(2);
        request.setSubject("测试商品");
        request.setChannelOrderNo("CH-1");
        request.setCreatedAtFrom("2026-01-01 00:00:00");
        request.setCreatedAtTo("2026-01-31 23:59:59");

        var result = service.page(request);

        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getPageSize()).isEqualTo(10);
        assertThat(result.getTotalPage()).isEqualTo(1);
        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getList()).hasSize(1);

        verify(orderRepository).page(anyLong(), anyLong(), queryCaptor.capture());
        OrderPageQuery query = queryCaptor.getValue();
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
    void createBatchShouldSaveAllAndReturnSuccessCount() {
        when(orderRepository.existsAnyByMerchantAndOutTradeNos(any(), any()))
                .thenReturn(List.of());
        stubSaveFillsId();

        OrderBatchCreateRespDTO resp = service.createBatch(batchRequest(3));

        assertThat(resp.getSuccessCount()).isEqualTo(3);
        assertThat(resp.getOrders()).hasSize(3);
        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository, times(3)).save(captor.capture());
        // 每单平台单号独立生成，商户单号透传
        assertThat(captor.getAllValues()).extracting(OrderEntity::getOutTradeNo)
                .containsExactly("OUT-1", "OUT-2", "OUT-3");
        assertThat(captor.getAllValues()).extracting(OrderEntity::getOrderNo)
                .allSatisfy(no -> assertThat(no).startsWith("P").hasSize(21));
        assertThat(resp.getOrders()).extracting(OrderCreateRespDTO::getOrderNo)
                .containsExactlyElementsOf(captor.getAllValues().stream()
                        .map(OrderEntity::getOrderNo).toList());
    }

    @Test
    void createBatchShouldRollbackWholeBatchWhenAnyOutTradeNoDuplicate() {
        // 第 2 单商户单号重复（exists 在查重阶段即命中，save 从未被调用）
        when(orderRepository.existsAnyByMerchantAndOutTradeNos(anyLong(), any()))
                .thenReturn(List.of("OUT-2"));

        assertThatThrownBy(() -> service.createBatch(batchRequest(3)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3003))
                .hasMessageContaining("OUT-2");
        verify(orderRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    void createBatchShouldThrowSystemErrorOnUniqueKeyConflictWithoutRetry() {
        when(orderRepository.existsAnyByMerchantAndOutTradeNos(any(), any()))
                .thenReturn(List.of());
        doThrow(new DuplicateKeyException("order_no uk"))
                .when(orderRepository).save(any(OrderEntity.class));

        assertThatThrownBy(() -> service.createBatch(batchRequest(2)))
                .isInstanceOf(SystemException.class)
                .hasMessageContaining("订单号重复");
        // 无重试语义：第一单 insert 一次即失败，第二单不再落库
        verify(orderRepository, times(1)).save(any(OrderEntity.class));
    }

    @Test
    void createBatchShouldRejectEmptyOrders() {
        assertThatThrownBy(() -> service.createBatch(new OrderBatchCreateReqDTO(List.of())))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(1001));
        verify(orderRepository, never()).save(any(OrderEntity.class));
    }
}
