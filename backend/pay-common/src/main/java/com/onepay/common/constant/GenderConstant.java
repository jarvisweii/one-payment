package com.onepay.common.constant;

/**
 * 性别常量（平台口径）：0-未知 1-男 2-女。
 * <p>通用属性口径，非支付业务语义；对接外部系统（如 GB/T 2261.1 或渠道差异口径）
 * 时由对应防腐层做映射，不改动本类。</p>
 */
public final class GenderConstant {

    /**
     * 性别码：未知
     */
    public static final int UNKNOWN = 0;

    /**
     * 性别码：男
     */
    public static final int MALE = 1;

    /**
     * 性别码：女
     */
    public static final int FEMALE = 2;

    /**
     * 性别描述：未知
     */
    public static final String UNKNOWN_DESC = "未知";

    /**
     * 性别描述：男
     */
    public static final String MALE_DESC = "男";

    /**
     * 性别描述：女
     */
    public static final String FEMALE_DESC = "女";

    private GenderConstant() {
    }
}
