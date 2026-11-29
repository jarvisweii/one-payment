package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 商户分页查询契约：过滤字段全部可空（null 时不过滤）。
 * <p>时间字段为 yyyy-MM-dd HH:mm:ss 格式字符串，避免跨序列化器的日期兼容问题。</p>
 */
@Data
public class MerchantPageQueryDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 页码（1 起）
     */
    private int page;

    /**
     * 每页条数
     */
    private int size;

    /**
     * 商户名称，模糊匹配
     */
    private String name;

    /**
     * 商户状态（0-待审核 1-启用 2-禁用 3-审核拒绝），精确匹配
     */
    private Integer status;

    /**
     * 创建时间范围起（yyyy-MM-dd HH:mm:ss，含）
     */
    private String createdAtFrom;

    /**
     * 创建时间范围止（yyyy-MM-dd HH:mm:ss，含）
     */
    private String createdAtTo;
}
