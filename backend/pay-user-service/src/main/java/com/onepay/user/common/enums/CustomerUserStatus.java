package com.onepay.user.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 普通用户状态：1-正常 0-冻结。
 */
@AllArgsConstructor
@Getter
public enum CustomerUserStatus {

    FROZEN(0, "冻结"),
    NORMAL(1, "正常");

    private final int code;
    private final String desc;

    /**
     * 是否为正常态
     */
    public boolean isNormal() {
        return this == NORMAL;
    }

    public static CustomerUserStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (CustomerUserStatus s : values()) {
            if (s.code == code) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知普通用户状态: " + code);
    }
}
