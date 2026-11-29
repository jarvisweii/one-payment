package com.onepay.common.constant;

/**
 * 通用字符串常量：仅收录无业务语义、跨服务通用的高频字符串。
 * <p>内容边界（backend/AGENTS.md §6.2）：业务口径的常量（如单号前缀、超级管理员用户名、
 * app_id 前缀）不进此类，留在各自服务的领域模型 / 编排层。</p>
 */
public final class StringConstant {

    /**
     * 空字符串
     */
    public static final String EMPTY = "";

    /**
     * 空格
     */
    public static final String SPACE = " ";

    /**
     * 斜杠
     */
    public static final String SLASH = "/";

    /**
     * 冒号
     */
    public static final String COLON = ":";

    /**
     * 分号
     */
    public static final String SEMICOLON = ";";

    /**
     * 逗号
     */
    public static final String COMMA = ",";

    /**
     * 点号
     */
    public static final String DOT = ".";

    /**
     * 下划线
     */
    public static final String UNDERSCORE = "_";

    /**
     * 连字符（短横线，即 dash）
     */
    public static final String DASH = "-";

    /**
     * 星号
     */
    public static final String ASTERISK = "*";

    /**
     * 换行符（LF）
     */
    public static final String NEWLINE = "\n";

    /**
     * 默认币种：人民币（ISO 4217）
     */
    public static final String CNY = "CNY";

    /**
     * 日期格式
     */
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    /**
     * 日期时间格式
     */
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * UTF-8 编码名
     */
    public static final String UTF_8 = "UTF-8";

    private StringConstant() {
    }
}
