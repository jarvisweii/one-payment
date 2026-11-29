package com.onepay.order.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态：0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款。
 * <p>5/6 退款态保留作为订单表结构兼容（2026-10-23 退款域代码已移除，后续重新设计）。</p>
 */
@AllArgsConstructor
@Getter
public enum OrderStatus {

    WAIT_PAY(0, "待支付"),
    PAYING(1, "支付中"),
    PAY_SUCCESS(2, "支付成功"),
    PAY_FAIL(3, "支付失败"),
    CLOSED(4, "已关闭"),
    REFUNDED(5, "已全额退款"),
    PART_REFUNDED(6, "已部分退款");

    private final int code;
    private final String desc;

    /**
     * 是否允许发起支付（待支付/支付中）
     */
    public boolean canPay() {
        return this == WAIT_PAY || this == PAYING;
    }

    /**
     * 是否终态（支付成功/支付失败/已关闭/已全额退款/已部分退款）
     */
    public boolean isFinal() {
        return this == PAY_SUCCESS || this == PAY_FAIL || this == CLOSED
                || this == REFUNDED || this == PART_REFUNDED;
    }

    public static OrderStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (OrderStatus s : values()) {
            if (s.code == code) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知订单状态: " + code);
    }
}
