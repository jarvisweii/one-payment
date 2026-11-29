package com.onepay.order.infrastructure.converter;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.infrastructure.persistence.entity.OrderPo;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * 领域模型 ↔ 持久化实体（单源 t_order，分表口径 2026-10-23）转换器测试
 * （直接实例化编译期生成的 Impl，不依赖 Spring）。
 */
class OrderPoConverterTest {

    private final OrderPoConverter converter = new OrderPoConverterImpl();

    private OrderDo order() {
        return OrderDo.create(202610251, "OUT-1", 1, 2, 100L, "测试商品",
                "https://notify.example.com", null, null);
    }

    @Test
    void toEntityShouldMapAllFieldsAndDomainStatusCode() {
        OrderDo order = OrderDo.restore(null, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.PAY_SUCCESS, 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "CH-001", "", "", null,
                LocalDateTime.of(2026, 1, 2, 12, 0), null, null, null);

        OrderPo entity = converter.toEntity(order);

        assertThat(entity.getOrderNo()).isEqualTo(order.getOrderNo());
        assertThat(entity.getMerchantNo()).isEqualTo(202610251);
        assertThat(entity.getOutTradeNo()).isEqualTo("OUT-1");
        // 单表直接写域状态码：PAY_SUCCESS=2
        assertThat(entity.getStatus()).isEqualTo(OrderStatus.PAY_SUCCESS.getCode()).isEqualTo(2);
        assertThat(entity.getPayChannel()).isEqualTo(1);
        assertThat(entity.getPayType()).isEqualTo(2);
        assertThat(entity.getSubject()).isEqualTo("测试商品");
        assertThat(entity.getAmount()).isEqualTo(100L);
        assertThat(entity.getCurrency()).isEqualTo("CNY");
        assertThat(entity.getNotifyUrl()).isEqualTo("https://notify.example.com");
        assertThat(entity.getChannelOrderNo()).isEqualTo("CH-001");
        assertThat(entity.getPayTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 12, 0));
        assertThat(entity.getRefundAmount()).isZero();
    }

    @Test
    void toEntityShouldLeaveIdAndAuditColumnsNull() {
        assertThat(converter.toEntity(order()).getId()).isNull();
        assertThat(converter.toEntity(order()).getCreatedAt()).isNull();
        assertThat(converter.toEntity(order()).getUpdatedAt()).isNull();
        assertThat(converter.toEntity(order()).getDeletedAt()).isNull();
    }

    @Test
    void updateEntityShouldSyncDomainStateWithoutTouchingIdAndAudit() {
        OrderPo entity = new OrderPo();
        entity.setId(7L);
        entity.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        OrderDo order = OrderDo.restore(null, "P20260101000000123456", 202610251, "OUT-1", 1, 2,
                OrderStatus.PAY_SUCCESS, 100L, 0L, "CNY", "测试商品",
                "https://notify.example.com", "CH-9", "", "", null,
                LocalDateTime.of(2026, 1, 2, 8, 0), null, null, null);

        converter.updateEntity(order, entity);

        assertThat(entity.getId()).isEqualTo(7L);
        assertThat(entity.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(entity.getStatus()).isEqualTo(OrderStatus.PAY_SUCCESS.getCode());
        assertThat(entity.getChannelOrderNo()).isEqualTo("CH-9");
        assertThat(entity.getPayTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 8, 0));
    }

    @Test
    void fromEntityShouldReconstituteDomainWithStatusRestored() {
        OrderPo entity = new OrderPo();
        entity.setId(7L);
        entity.setOrderNo("P20260101000000123456");
        entity.setMerchantNo(202610251);
        entity.setOutTradeNo("OUT-1");
        entity.setAmount(1000L);
        entity.setCurrency("CNY");
        entity.setNotifyUrl("");
        entity.setStatus(OrderStatus.PART_REFUNDED.getCode());
        entity.setPayChannel(2);
        entity.setPayType(3);
        entity.setRefundAmount(400L);
        entity.setSubject("测试商品");
        entity.setChannelOrderNo("CH-9");
        entity.setExpireTime(LocalDateTime.of(2026, 1, 3, 0, 0));
        entity.setPayTime(LocalDateTime.of(2026, 1, 2, 8, 0));

        OrderDo order = converter.fromEntity(entity);

        assertThat(order.getId()).isEqualTo(7L);
        assertThat(order.getOrderNo()).isEqualTo("P20260101000000123456");
        assertThat(order.getMerchantNo()).isEqualTo(202610251);
        assertThat(order.getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(order.getPayChannel()).isEqualTo(2);
        assertThat(order.getPayType()).isEqualTo(3);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PART_REFUNDED);
        assertThat(order.getAmount()).isEqualTo(1000L);
        assertThat(order.getRefundAmount()).isEqualTo(400L);
        assertThat(order.getCurrency()).isEqualTo("CNY");
        assertThat(order.getSubject()).isEqualTo("测试商品");
        assertThat(order.getChannelOrderNo()).isEqualTo("CH-9");
        assertThat(order.getExpireTime()).isEqualTo(LocalDateTime.of(2026, 1, 3, 0, 0));
        assertThat(order.getPayTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 8, 0));
        assertThat(order.getCloseTime()).isNull();
    }

    @Test
    void fromEntityShouldMapNullStatusToNull() {
        OrderPo entity = new OrderPo();
        entity.setStatus(null);

        assertThat(converter.fromEntity(entity).getStatus()).isNull();
    }

    @Test
    void fromEntityShouldPreserveNullsAsIs() {
        OrderDo order = converter.fromEntity(new OrderPo());

        assertThat(order.getId()).isNull();
        assertThat(order.getOrderNo()).isNull();
        assertThat(order.getMerchantNo()).isNull();
        assertThat(order.getAmount()).isNull();
        assertThat(order.getRefundAmount()).isNull();
        assertThat(order.getCurrency()).isNull();
        assertThat(order.getSubject()).isNull();
        assertThat(order.getExpireTime()).isNull();
    }

    @Test
    void fromEntityShouldReturnNullOnNullEntity() {
        assertThat(converter.fromEntity(null)).isNull();
    }
}
