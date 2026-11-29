package com.onepay.common.constant;

/**
 * 是否启用标志：1-启用 0-禁用。
 * <p>通用启用 / 禁用开关口径；特定业务实体的状态机
 * （如管理端用户 {@code AdminUserStatus}）仍归领域枚举，不复用本类。</p>
 */
public final class EnabledConstant {

    /**
     * 启用
     */
    public static final int ENABLED = 1;

    /**
     * 禁用
     */
    public static final int DISABLED = 0;

    /**
     * 描述：启用
     */
    public static final String ENABLED_DESC = "启用";

    /**
     * 描述：禁用
     */
    public static final String DISABLED_DESC = "禁用";

    private EnabledConstant() {
    }
}
