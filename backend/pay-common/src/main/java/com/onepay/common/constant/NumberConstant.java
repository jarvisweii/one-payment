package com.onepay.common.constant;

/**
 * 通用数值常量（int）：常用小整数与十进制数量级（直到亿）。
 * <p>内容边界（backend/AGENTS.md §6.2）：业务口径的数值（如费率上限、订单金额上限、
 * 状态码、单批上限）不进此类，留在各自服务的领域模型 / 枚举。</p>
 */
public final class NumberConstant {

    /**
     * 负一
     */
    public static final int NEGATIVE_ONE = -1;

    /**
     * 零
     */
    public static final int ZERO = 0;

    /**
     * 一
     */
    public static final int ONE = 1;

    /**
     * 二
     */
    public static final int TWO = 2;

    /**
     * 三
     */
    public static final int THREE = 3;

    /**
     * 四
     */
    public static final int FOUR = 4;

    /**
     * 五
     */
    public static final int FIVE = 5;

    /**
     * 六
     */
    public static final int SIX = 6;

    /**
     * 七
     */
    public static final int SEVEN = 7;

    /**
     * 八
     */
    public static final int EIGHT = 8;

    /**
     * 九
     */
    public static final int NINE = 9;

    /**
     * 十
     */
    public static final int TEN = 10;

    /**
     * 百
     */
    public static final int HUNDRED = 100;

    /**
     * 千
     */
    public static final int THOUSAND = 1_000;

    /**
     * 百万
     */
    public static final int MILLION = 1_000_000;

    /**
     * 十亿（10⁹；int 上限约 21.4 亿，超过请勿使用本类承载）
     */
    public static final int BILLION = 1_000_000_000;

    private NumberConstant() {
    }
}
