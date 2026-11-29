package com.onepay.user.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 管理端用户状态：1-启用 0-禁用。
 */
@AllArgsConstructor
@Getter
public enum AdminUserStatus {

    DISABLED(0, "禁用"),
    ENABLED(1, "启用");

    private final int code;
    private final String desc;

    /**
     * 是否为启用态
     */
    public boolean isEnabled() {
        return this == ENABLED;
    }

    public static AdminUserStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (AdminUserStatus s : values()) {
            if (s.code == code) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知管理端用户状态: " + code);
    }
}
