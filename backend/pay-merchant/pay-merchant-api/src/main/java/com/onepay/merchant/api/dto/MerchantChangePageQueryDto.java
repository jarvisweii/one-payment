package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 商户变更流水分页查询契约：status 可空（null 时不过滤）。
 */
@Data
public class MerchantChangePageQueryDto implements Serializable {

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
     * 审核状态（0-待审核 1-已通过 2-已拒绝），精确匹配；null 时不过滤
     */
    private Integer status;
}
