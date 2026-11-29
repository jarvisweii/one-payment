package com.onepay.merchant.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商户状态：0-待审核 1-启用 2-禁用 3-审核拒绝。
 */
@AllArgsConstructor
@Getter
public enum MerchantStatus {

    WAIT_AUDIT(0, "待审核"),
    ENABLED(1, "启用"),
    DISABLED(2, "禁用"),
    REJECTED(3, "审核拒绝");

    private final int code;
    private final String desc;

    /**
     * 是否允许编辑（当前口径：编辑始终允许，此方法预留语义化入口）
     */
    public boolean canEdit() {
        return true;
    }

    /**
     * 是否允许审核（仅待审核）
     */
    public boolean canAudit() {
        return this == WAIT_AUDIT;
    }

    /**
     * 是否允许启用/禁用切换（仅启用或禁用之间）
     */
    public boolean canToggle() {
        return this == ENABLED || this == DISABLED;
    }

    public static MerchantStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MerchantStatus s : values()) {
            if (s.code == code) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知商户状态: " + code);
    }
}
