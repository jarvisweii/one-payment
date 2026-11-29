package com.onepay.order.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.page.Page;
import com.onepay.order.adapter.dto.OrderPageQueryDto;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.app.converter.OrderVoConverter;
import com.onepay.order.app.converter.OrderVoConverterImpl;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import java.time.LocalDateTime;
import java.util.List;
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
    private OrderVoConverter dtoConverter = new OrderVoConverterImpl();

    @InjectMocks
    private OrderAdminServiceImpl service;

    private OrderDo savedOrder(int status) {
        return OrderDo.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(status), 100L, 0L, "CNY", "测试商品",
                "", "", "", "", null, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null);
    }

    @Test
    void pageShouldDelegateFiltersToSingleTableQuery() {
        when(orderRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(savedOrder(0))));
        ArgumentCaptor<OrderPageQuery> queryCaptor = ArgumentCaptor.forClass(OrderPageQuery.class);

        OrderPageQueryDto request = new OrderPageQueryDto();
        request.setPage(2);
        request.setSize(5);
        request.setMerchantNo(202610251);

        Page<OrderQueryVo> result = service.page(request);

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
    void pageWithFiltersShouldMapAllCommonFields() {
        when(orderRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(savedOrder(OrderStatus.PART_REFUNDED.getCode()))));
        ArgumentCaptor<OrderPageQuery> queryCaptor = ArgumentCaptor.forClass(OrderPageQuery.class);

        OrderPageQueryDto request = new OrderPageQueryDto();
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
