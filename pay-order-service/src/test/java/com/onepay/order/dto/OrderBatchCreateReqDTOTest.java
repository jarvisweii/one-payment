package com.onepay.order.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.order.common.enums.OrderErrorCode;
import com.onepay.order.service.domain.Order;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * OrderBatchCreateReqDTO 测试：toDomains 逐元素委托工厂、空列表防御、级联校验注解存在性。
 */
class OrderBatchCreateReqDTOTest {

    private OrderCreateReqDTO req(String outTradeNo) {
        return OrderCreateReqDTO.builder()
                .merchantNo(202610251).outTradeNo(outTradeNo).amount(100L)
                .payChannel(1).payType(2).subject("测试商品")
                .build();
    }

    @Test
    void toDomainsShouldDelegateEachElementToDomainFactory() {
        var batch = new OrderBatchCreateReqDTO(List.of(req("OUT-1"), req("OUT-2")));

        List<Order> domains = batch.toDomains();

        assertThat(domains).hasSize(2);
        assertThat(domains.get(0).getOutTradeNo()).isEqualTo("OUT-1");
        assertThat(domains.get(1).getOutTradeNo()).isEqualTo("OUT-2");
        // 与单个口径一致：单号由领域工厂生成
        assertThat(domains.get(0).getOrderNo()).startsWith("P").hasSize(21);
        assertThat(domains.get(1).getOrderNo()).isNotEqualTo(domains.get(0).getOrderNo());
    }

    @Test
    void toDomainShouldPropagateFactoryValidationFailure() {
        // 元素金额非法时，toDomains 委托工厂抛 3004（防御口径：service 前置校验外的兜底）
        var batch = new OrderBatchCreateReqDTO(List.of(req("OUT-1"),
                OrderCreateReqDTO.builder().merchantNo(202610251).outTradeNo("OUT-2")
                        .amount(Order.MAX_AMOUNT + 1)
                        .payChannel(1).payType(2).subject("测试商品").build()));

        assertThatThrownBy(batch::toDomains)
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode().getCode())
                        .isEqualTo(OrderErrorCode.ORDER_AMOUNT_INVALID.getCode()));
    }

    @Test
    void annotationsShouldGuardEmptyAndOversizedBatch() throws NoSuchFieldException {
        var field = OrderBatchCreateReqDTO.class.getDeclaredField("orders");
        assertThat(field.getAnnotation(jakarta.validation.constraints.NotEmpty.class)).isNotNull();
        var size = field.getAnnotation(jakarta.validation.constraints.Size.class);
        assertThat(size).isNotNull();
        assertThat(size.max()).isEqualTo(100);
        // 级联校验注解存在，保证元素 JSR-380 在 controller @Valid 时触发
        assertThat(field.getAnnotation(jakarta.validation.Valid.class)).isNotNull();
    }
}
