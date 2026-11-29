package com.onepay.common.constant;

/**
 * 通用布尔标志常量：1-是（true） 0-否（false），与建表规范的类型 / 开关字段
 * （TINYINT，1-是 0-否）对齐。
 * <p>专用语义请使用 {@link DeletedConstant}（是否删除）与 {@link EnabledConstant}
 * （是否启用），避免 1/0 的语义混淆；业务实体的状态机（如管理端用户
 * AdminUserStatus）仍归领域枚举。</p>
 */
public final class BoolConstant {

    /**
     * 是（true）
     */
    public static final int TRUE = 1;

    /**
     * 否（false）
     */
    public static final int FALSE = 0;

    /**
     * 描述：是
     */
    public static final String TRUE_DESC = "是";

    /**
     * 描述：否
     */
    public static final String FALSE_DESC = "否";

    private BoolConstant() {
    }
}
