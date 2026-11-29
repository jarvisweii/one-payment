package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 商户审核契约：approved = true 通过（→ 启用并生成两对密钥），false 拒绝（→ 审核拒绝）。
 */
@Data
public class MerchantAuditDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户编号，平台生成，全局唯一（定位商户）
     */
    private Integer merchantNo;

    /**
     * 是否通过：true-通过（启用） false-拒绝
     */
    private Boolean approved;

    /**
     * 审核备注
     */
    private String remark;
}
