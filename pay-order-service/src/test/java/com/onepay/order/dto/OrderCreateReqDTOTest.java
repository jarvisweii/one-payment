package com.onepay.order.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.order.common.enums.OrderStatus;
import com.onepay.order.service.domain.Order;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@link OrderCreateReqDTO#toDomain()} 委托断言：字段透传、
 * 校验与默认值由领域工厂承载（非法金额抛 3004、currency 默认 CNY）。
 */
class OrderCreateReqDTOTest {

    private OrderCreateReqDTO request(Long amount, String currency) {
        return OrderCreateReqDTO.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(amount)
                .payChannel(1).payType(2).subject("测试商品")
                .notifyUrl("https://notify.example.com").currency(currency)
                .expireTime(LocalDateTime.of(2026, 1, 3, 0, 0))
                .build();
    }

    @Test
    void toDomainShouldPassThroughFields() {
        Order order = request(100L, "USD").toDomain();

        assertThat(order.getMerchantNo()).isEqualTo(202610251);
        assertThat(order.getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(order.getPayChannel()).isEqualTo(1);
        assertThat(order.getPayType()).isEqualTo(2);
        assertThat(order.getAmount()).isEqualTo(100L);
        assertThat(order.getSubject()).isEqualTo("测试商品");
        assertThat(order.getNotifyUrl()).isEqualTo("https://notify.example.com");
        assertThat(order.getCurrency()).isEqualTo("USD");
        assertThat(order.getExpireTime()).isEqualTo(LocalDateTime.of(2026, 1, 3, 0, 0));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.WAIT_PAY);
        assertThat(order.getOrderNo()).startsWith("P");
    }

    @Test
    void toDomainShouldThrow3004WhenAmountIllegal() {
        OrderCreateReqDTO bad = request(0L, null);

        assertThatThrownBy(() -> bad.toDomain())
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode()).isEqualTo(3004));
    }

    @Test
    void toDomainShouldDefaultCurrencyToCny() {
        Order order = request(100L, "  ").toDomain();

        assertThat(order.getCurrency()).isEqualTo("CNY");
    }

    @Test
    void commonFieldsShouldBeValidatedByJsr380() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        OrderCreateReqDTO bad = request(-1L, null);
        bad.setMerchantNo(null);

        Set<ConstraintViolation<OrderCreateReqDTO>> violations = validator.validate(bad);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("merchantNo", "amount");
    }

    @Test
    void toDomainShouldDefaultRefundToZero() {
        OrderCreateReqDTO bare = OrderCreateReqDTO.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .build();

        Order order = bare.toDomain();

        assertThat(order.getNotifyUrl()).isEmpty();
        assertThat(order.getRefundAmount()).isZero();
    }
}
