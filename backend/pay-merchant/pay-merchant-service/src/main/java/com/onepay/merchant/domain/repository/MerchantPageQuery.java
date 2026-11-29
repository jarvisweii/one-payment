package com.onepay.merchant.domain.repository;

import java.time.LocalDateTime;

/**
 * 商户分页查询条件（仓储查询契约，领域层持有）：t_merchant 常用过滤列，
 * 全部可空（null 时不过滤）。app 层负责把请求 DTO 映射到此对象。
 */
public record MerchantPageQuery(
        String name,
        Integer status,
        LocalDateTime createdAtFrom,
        LocalDateTime createdAtTo
) {
}
