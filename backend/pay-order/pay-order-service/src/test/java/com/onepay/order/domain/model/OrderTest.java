package com.onepay.order.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.order.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class OrderDoTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private OrderDo newOrder() {
        return OrderDo.create(202610251, "OUT-1", 1, 2, 100L, "测试商品",
                "https://notify.example.com", null, null);
    }

    // ==================== create 校验 ====================

    @Test
    void createShouldApplyDefaults() {
        OrderDo order = OrderDo.create(202610251, "OUT-1", 1, 2, 100L, "测试商品",
                null, null, null);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.WAIT_PAY);
        assertThat(order.getCurrency()).isEqualTo("CNY");
        assertThat(order.getNotifyUrl()).isEmpty();
        assertThat(order.getChannelOrderNo()).isEmpty();
        assertThat(order.getRefundAmount()).isZero();
        assertThat(order.isFinal()).isFalse();
    }

    @Test
    void createShouldGeneratePRefixed21DigitOrderNo() {
        assertThat(newOrder().getOrderNo()).startsWith("P").hasSize(21).matches("P\\d{20}");
    }

    @Test
    void createShouldRejectNullMerchantNo() {
        assertThatThrownBy(() -> OrderDo.create(null, "OUT-1", 1, 2, 100L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectBlankOutTradeNo() {
        assertThatThrownBy(() -> OrderDo.create(202610251, " ", 1, 2, 100L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectZeroAmount() {
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 1, 2, 0L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectAmountOverLimit() {
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 1, 2, OrderDo.MAX_AMOUNT + 1, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldAcceptAmountAtLimit() {
        assertThat(OrderDo.create(202610251, "OUT-1", 1, 2, OrderDo.MAX_AMOUNT, "s", null, null, null)
                .getAmount()).isEqualTo(OrderDo.MAX_AMOUNT);
    }

    @Test
    void createShouldRejectIllegalPayChannel() {
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 0, 2, 100L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 4, 2, 100L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectNullPayTypeAndBlankSubject() {
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 1, null, 100L, "s", null, null, null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> OrderDo.create(202610251, "OUT-1", 1, 2, 100L, "", null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== 退款域已移除（2026-10-23） ====================
    // applyRefund 随退款域删除；refund_amount 字段与 REFUNDED/PART_REFUNDED 枚举值保留为
    // 订单表结构兼容，故此处仅保留"新建订单退款累计为 0"的默认值断言（见 createShouldApplyDefaults）。
}
