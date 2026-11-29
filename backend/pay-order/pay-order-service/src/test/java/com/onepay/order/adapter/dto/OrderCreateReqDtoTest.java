package com.onepay.order.adapter.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * OrderCreateReqDto 测试：HTTP 契约校验（JSR-380）。
 * <p>领域组装断言已随 {@code toDomain()} 收敛到 app 层后移除——
 * 工厂校验与默认值行为由领域测试 {@code OrderDoTest} 覆盖。</p>
 */
class OrderCreateReqDtoTest {

    private OrderCreateReqDto request(Long amount, String currency) {
        return OrderCreateReqDto.builder()
                .merchantNo(202610251).outTradeNo("OUT-1").amount(amount)
                .payChannel(1).payType(2).subject("测试商品")
                .notifyUrl("https://notify.example.com").currency(currency)
                .expireTime(LocalDateTime.of(2026, 1, 3, 0, 0))
                .build();
    }

    @Test
    void commonFieldsShouldBeValidatedByJsr380() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        OrderCreateReqDto bad = request(-1L, null);
        bad.setMerchantNo(null);

        Set<ConstraintViolation<OrderCreateReqDto>> violations = validator.validate(bad);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .contains("merchantNo", "amount");
    }
}
