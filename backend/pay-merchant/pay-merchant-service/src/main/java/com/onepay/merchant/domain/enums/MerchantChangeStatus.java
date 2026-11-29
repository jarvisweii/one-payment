package com.onepay.merchant.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商户变更流水审核状态：0-待审核 1-已通过（变更已生效） 2-已拒绝。
 */
@AllArgsConstructor
@Getter
public enum MerchantChangeStatus {

    PENDING(0, "待审核"),
    APPROVED(1, "已通过"),
    REJECTED(2, "已拒绝");

    private final int code;
    private final String desc;

    public static MerchantChangeStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MerchantChangeStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知商户变更流水状态: " + code);
    }
}
