package com.onepay.user.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 管理端用户角色：1-管理员 2-运营。
 */
@AllArgsConstructor
@Getter
public enum AdminRole {

    ADMIN(1, "管理员"),
    OPERATOR(2, "运营");

    private final int code;
    private final String desc;

    public static AdminRole fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (AdminRole role : values()) {
            if (role.code == code) {
                return role;
            }
        }
        throw new IllegalArgumentException("未知管理端用户角色: " + code);
    }
}
