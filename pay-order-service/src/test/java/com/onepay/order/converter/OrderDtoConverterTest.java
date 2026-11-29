package com.onepay.order.converter;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.order.dto.OrderCreateReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.entity.OrderEntity;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * 订单 DTO 转换器测试（单源 t_order，分表口径 2026-10-23；
 * 直接实例化编译期生成的 Impl，不依赖 Spring）。
 */
class OrderDtoConverterTest {

    private final OrderDtoConverter converter = new OrderDtoConverterImpl();

    private OrderEntity entity() {
        OrderEntity e = new OrderEntity();
        e.setId(1L);
        e.setOrderNo("P20260101000000123456");
        e.setMerchantNo(202610251);
        e.setOutTradeNo("OUT-1");
        e.setAmount(100L);
        e.setCurrency("CNY");
        e.setNotifyUrl("https://notify.example.com");
        e.setStatus(2);
        e.setPayChannel(1);
        e.setPayType(2);
        e.setSubject("测试商品");
        e.setChannelOrderNo("CH-1");
        e.setErrCode("");
        e.setErrMsg("");
        e.setRefundAmount(30L);
        e.setExpireTime(LocalDateTime.of(2026, 1, 3, 0, 0));
        e.setPayTime(LocalDateTime.of(2026, 1, 2, 8, 0));
        e.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        e.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 8, 0));
        return e;
    }

    @Test
    void toDomainShouldDelegateToDomainFactory() {
        OrderCreateReqDTO request = OrderCreateReqDTO.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .build();

        assertThat(converter.toDomain(request).getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(converter.toDomain(request).getOrderNo()).startsWith("P");
    }

    @Test
    void toQueryDTOShouldMapAllFieldsIncludingStatusDesc() {
        OrderQueryRespDTO dto = converter.toQueryDTO(entity());

        assertThat(dto.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(dto.getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(dto.getMerchantNo()).isEqualTo(202610251);
        assertThat(dto.getPayChannel()).isEqualTo(1);
        assertThat(dto.getPayType()).isEqualTo(2);
        assertThat(dto.getStatus()).isEqualTo(2);
        assertThat(dto.getStatusDesc()).isEqualTo("支付成功");
        assertThat(dto.getAmount()).isEqualTo(100L);
        assertThat(dto.getRefundAmount()).isEqualTo(30L);
        assertThat(dto.getCurrency()).isEqualTo("CNY");
        assertThat(dto.getSubject()).isEqualTo("测试商品");
        assertThat(dto.getNotifyUrl()).isEqualTo("https://notify.example.com");
        assertThat(dto.getChannelOrderNo()).isEqualTo("CH-1");
        assertThat(dto.getErrCode()).isEmpty();
        assertThat(dto.getErrMsg()).isEmpty();
        assertThat(dto.getExpireTime()).isEqualTo(LocalDateTime.of(2026, 1, 3, 0, 0));
        assertThat(dto.getPayTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 8, 0));
        assertThat(dto.getCloseTime()).isNull();
        assertThat(dto.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(dto.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 2, 8, 0));
    }

    @Test
    void toQueryDTOShouldMapNullStatusToNullDesc() {
        OrderEntity entity = entity();
        entity.setStatus(null);

        OrderQueryRespDTO dto = converter.toQueryDTO(entity);

        assertThat(dto.getStatus()).isNull();
        assertThat(dto.getStatusDesc()).isNull();
    }

    @Test
    void toQuerySimpleDTOShouldKeepCoreFieldsOnly() {
        OrderQueryRespDTO dto = converter.toQuerySimpleDTO(entity());

        assertThat(dto.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(dto.getMerchantNo()).isEqualTo(202610251);
        assertThat(dto.getPayChannel()).isEqualTo(1);
        assertThat(dto.getStatus()).isEqualTo(2);
        assertThat(dto.getStatusDesc()).isEqualTo("支付成功");
        assertThat(dto.getAmount()).isEqualTo(100L);
        assertThat(dto.getSubject()).isEqualTo("测试商品");
        assertThat(dto.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void toQuerySimpleDTOShouldNullOutNonCoreFields() {
        OrderQueryRespDTO dto = converter.toQuerySimpleDTO(entity());

        assertThat(dto.getOutTradeNo()).isNull();
        assertThat(dto.getPayType()).isNull();
        assertThat(dto.getRefundAmount()).isNull();
        assertThat(dto.getCurrency()).isNull();
        assertThat(dto.getNotifyUrl()).isNull();
        assertThat(dto.getChannelOrderNo()).isNull();
        assertThat(dto.getErrCode()).isNull();
        assertThat(dto.getErrMsg()).isNull();
        assertThat(dto.getExpireTime()).isNull();
        assertThat(dto.getPayTime()).isNull();
        assertThat(dto.getCloseTime()).isNull();
        assertThat(dto.getUpdatedAt()).isNull();
    }
}
