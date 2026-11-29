package com.onepay.common.util;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 平台业务单号工具类：前缀 + yyyyMMddHHmmss + 6位随机数字。
 * <p>订单前缀 P（总长 21），代付订单前缀 T（同构 21 位），退款订单前缀 R（同构 21 位），商户变更流水前缀 C（同构 21 位）。</p>
 */
public final class OrderNoGenerator {

    /**
     * 订单单号前缀
     */
    public static final String PREFIX_ORDER = "P";

    /**
     * 代付订单单号前缀
     */
    public static final String PREFIX_PAYOUT = "T";

    /**
     * 退款订单单号前缀
     */
    public static final String PREFIX_REFUND = "R";

    /**
     * 商户变更流水单号前缀
     */
    public static final String PREFIX_MERCHANT_CHANGE = "C";

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private OrderNoGenerator() {
    }

    public static String generate() {
        return generate(PREFIX_ORDER);
    }

    /**
     * 指定前缀生成单号：前缀 + yyyyMMddHHmmss + 6位随机数字。
     */
    public static String generate(String prefix) {
        String random = String.format("%06d", RANDOM.nextInt(1_000_000));
        return prefix + LocalDateTime.now().format(TS) + random;
    }
}
