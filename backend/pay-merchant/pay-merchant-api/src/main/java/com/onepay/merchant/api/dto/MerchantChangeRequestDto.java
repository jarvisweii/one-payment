package com.onepay.merchant.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户变更流水契约：创建 / 更新申请与审核结果出参。
 */
@Data
public class MerchantChangeRequestDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 变更流水号，平台生成，全局唯一
     */
    private String requestNo;

    /**
     * 商户编号：更新时为目标商户；创建时为空（审核通过时生成）
     */
    private Integer merchantNo;

    /**
     * 变更类型：1-创建 2-更新
     */
    private Integer changeType;

    /**
     * 变更类型描述
     */
    private String changeTypeDesc;

    /**
     * 商户名称（变更内容）
     */
    private String name;

    /**
     * 联系人（变更内容）
     */
    private String contact;

    /**
     * 联系电话（变更内容）
     */
    private String phone;

    /**
     * 联系邮箱（变更内容）
     */
    private String email;

    /**
     * 费率，万分比（60 = 0.6%）
     */
    private Integer feeRate;

    /**
     * 备注（变更内容）
     */
    private String remark;

    /**
     * 审核状态：0-待审核 1-已通过 2-已拒绝
     */
    private Integer status;

    /**
     * 审核状态描述
     */
    private String statusDesc;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核备注（拒绝原因等）
     */
    private String auditRemark;

    /**
     * 提交时间
     */
    private LocalDateTime createdAt;
}
