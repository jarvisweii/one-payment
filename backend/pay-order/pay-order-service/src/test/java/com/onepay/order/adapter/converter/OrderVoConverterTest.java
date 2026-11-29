package com.onepay.order.adapter.converter;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.support.OrderDoFixture;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * 订单 DTO 转换器测试（app 层出参组装，单源领域模型，分表口径 2026-10-23；
 * 直接实例化编译期生成的 Impl，不依赖 Spring）。
 */
class OrderVoConverterTest {

    private final OrderVoConverter converter = new OrderVoConverterImpl();

    private OrderDo order() {
        return OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.fromCode(2), 100L, 30L, "CNY", "测试商品",
                "https://notify.example.com", "CH-1", "", "",
                LocalDateTime.of(2026, 1, 3, 0, 0),
                LocalDateTime.of(2026, 1, 2, 8, 0), null,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 8, 0));
    }

    @Test
    void toQueryDTOShouldMapAllFieldsIncludingStatusDesc() {
        OrderQueryVo dto = converter.toQueryVo(order());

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
        OrderDo order = OrderDoFixture.restore(1L, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                null, 100L, 30L, "CNY", "测试商品",
                "https://notify.example.com", "CH-1", "", "",
                LocalDateTime.of(2026, 1, 3, 0, 0),
                LocalDateTime.of(2026, 1, 2, 8, 0), null,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 2, 8, 0));

        OrderQueryVo dto = converter.toQueryVo(order);

        assertThat(dto.getStatus()).isNull();
        assertThat(dto.getStatusDesc()).isNull();
    }

    @Test
    void toQuerySimpleDTOShouldKeepCoreFieldsOnly() {
        OrderQueryVo dto = converter.toQuerySimpleVo(order());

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
        OrderQueryVo dto = converter.toQuerySimpleVo(order());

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
