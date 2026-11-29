package com.onepay.order.service.admin.impl;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.order.common.enums.OrderStatus;
import com.onepay.order.converter.OrderDtoConverter;
import com.onepay.order.converter.OrderDtoConverterImpl;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.persistence.repository.OrderPageQuery;
import com.onepay.order.persistence.repository.OrderRepository;
import java.time.LocalDateTime;
import java.util.List;

import com.onepay.order.service.impl.OrderAdminServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderAdminServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private OrderDtoConverter dtoConverter = new OrderDtoConverterImpl();

    @InjectMocks
    private OrderAdminServiceImpl service;

    private OrderEntity savedEntity() {
        OrderEntity e = new OrderEntity();
        e.setId(1L);
        e.setOrderNo("P20260101000000123456");
        e.setMerchantNo(202610251);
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
        request.setMerchantNo(202610251);

        com.onepay.common.page.Page<OrderQueryRespDTO> result = service.page(request);

        verify(orderRepository).page(eq(2L), eq(5L), queryCaptor.capture());
        OrderPageQuery query = queryCaptor.getValue();
        assertThat(query.merchantNo()).isEqualTo(202610251);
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
        request.setMerchantNo(202610251);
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
}
