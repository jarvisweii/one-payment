package com.onepay.order.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单类型：1-订单（order） 2-代付（payout） 3-退款（refund）。
 * <p><b>当前仅 ORDER 受理，PAYOUT/REFUND 预留</b>（2026-10-23 代付/退款代码已移除，
 * 保留枚举值以兼容数据库与未来扩展）。</p>
 * <p>TINYINT 语义：落库/出入参均为数字码（1/2/3）而非枚举名。序列化侧由
 * {@link #getCode()} 上的 {@code @JsonValue} 输出数字码（响应中的 orderType 为 1/2/3，
 * 与请求体 orderType 字段完全一致）；反序列化侧由 {@link #fromCode(Integer)}
 * 的 {@code @JsonCreator} 接收数字码。二者并存是 Jackson 支持的对称写法（同一类型一个
 * {@code @JsonValue}、一个 {@code @JsonCreator}，互不冲突）。</p>
 */
@AllArgsConstructor
@Getter
public enum OrderType {

    ORDER(1, "订单"),
    PAYOUT(2, "代付"),
    REFUND(3, "退款");

    private final int code;
    private final String desc;

    /**
     * 数字码（Lombok 不再生成同名访问器）：显式声明以便承载 {@code @JsonValue}，
     * 保证响应 JSON 中 orderType 序列化为 1/2/3 而非枚举名。
     */
    @JsonValue
    public int getCode() {
        return code;
    }

    /**
     * 按数字码还原枚举：未知码抛 IllegalArgumentException，null 返回 null（与 OrderStatus 口径一致）。
     */
    @JsonCreator
    public static OrderType fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (OrderType t : values()) {
            if (t.code == code) {
                return t;
            }
        }
        throw new IllegalArgumentException("未知订单类型: " + code);
    }
}
