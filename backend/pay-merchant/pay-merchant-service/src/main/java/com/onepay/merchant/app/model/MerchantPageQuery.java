package com.onepay.merchant.app.model;

import java.time.LocalDateTime;

/**
 * 商户分页查询（app 层读查询）：过滤字段全部可空；
 * 时间为解析后的 LocalDateTime（adapter 层完成字符串解析）。
 */
public record MerchantPageQuery(
        int page,
        int size,
        String name,
        Integer status,
        LocalDateTime createdAtFrom,
        LocalDateTime createdAtTo) {
}
