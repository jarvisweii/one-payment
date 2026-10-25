package com.onepay.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.onepay.common.page.PageRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * PageRequest 绑定可用性测试：默认值（未传参时 Spring MVC 绑定结果）、setter 写入，
 * 以及字段级 @Min/@Max 在 Bean Validation 下的越界行为（controller 层 @Valid 生效的同一约束）。
 */
class PageRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void defaultsShouldBeOneAndTen() {
        PageRequest request = new PageRequest();

        assertThat(request.getPage()).isEqualTo(1);
        assertThat(request.getSize()).isEqualTo(10);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void settersShouldBindExplicitValues() {
        PageRequest request = new PageRequest();
        request.setPage(3);
        request.setSize(50);

        assertThat(request.getPage()).isEqualTo(3);
        assertThat(request.getSize()).isEqualTo(50);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void pageBelowOneShouldBeRejected() {
        PageRequest request = new PageRequest();
        request.setPage(0);

        Set<ConstraintViolation<PageRequest>> violations = validator.validate(request);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString()).containsExactly("page");
    }

    @Test
    void sizeOutOfRangeShouldBeRejected() {
        PageRequest request = new PageRequest();
        request.setSize(101);

        Set<ConstraintViolation<PageRequest>> violations = validator.validate(request);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString()).containsExactly("size");
    }
}
