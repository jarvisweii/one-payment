package com.onepay.order.adapter.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * OrderBatchCreateReqDto 测试：级联校验注解存在性（批量组装已收敛到 app 层，
 * toDomains 断言随方法移除；工厂行为由领域测试 OrderDoTest 覆盖）。
 */
class OrderBatchCreateReqDtoTest {

    @Test
    void annotationsShouldGuardEmptyAndOversizedBatch() throws NoSuchFieldException {
        var field = OrderBatchCreateReqDto.class.getDeclaredField("orders");
        assertThat(field.getAnnotation(jakarta.validation.constraints.NotEmpty.class)).isNotNull();
        var size = field.getAnnotation(jakarta.validation.constraints.Size.class);
        assertThat(size).isNotNull();
        assertThat(size.max()).isEqualTo(100);
        // 级联校验注解存在，保证元素 JSR-380 在 controller @Valid 时触发
        assertThat(field.getAnnotation(jakarta.validation.Valid.class)).isNotNull();
        // 元素类型为订单创建契约
        assertThat(field.getType()).isEqualTo(List.class);
    }
}
