package com.onepay.merchant.api.dto;

import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 商户变更流水分页响应契约：page / pageSize / total 回显，records 为当前页流水列表。
 */
@Data
public class MerchantChangePageRespDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 页码（1 起）
     */
    private int page;

    /**
     * 每页条数
     */
    private int pageSize;

    /**
     * 总条数
     */
    private long total;

    /**
     * 当前页变更流水列表
     */
    private List<MerchantChangeRequestDto> records;
}
