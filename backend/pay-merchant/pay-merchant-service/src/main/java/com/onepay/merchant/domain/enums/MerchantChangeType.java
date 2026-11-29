package com.onepay.merchant.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商户变更类型：1-创建（审核通过后登记商户） 2-更新（审核通过后更新商户资料）。
 */
@AllArgsConstructor
@Getter
public enum MerchantChangeType {

    CREATE(1, "创建"),
    UPDATE(2, "更新");

    private final int code;
    private final String desc;

    public static MerchantChangeType fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MerchantChangeType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知商户变更类型: " + code);
    }
}
