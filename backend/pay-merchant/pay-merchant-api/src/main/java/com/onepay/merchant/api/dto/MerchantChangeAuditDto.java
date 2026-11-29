package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 商户变更流水审核契约：approved = true 通过（变更生效），false 拒绝。
 */
@Data
public class MerchantChangeAuditDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 变更流水号，平台生成，全局唯一（定位流水）
     */
    private String requestNo;

    /**
     * 是否通过：true-通过（变更生效） false-拒绝
     */
    private Boolean approved;

    /**
     * 审核备注（拒绝原因等）
     */
    private String auditRemark;
}
