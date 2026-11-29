package com.onepay.merchant.domain.model;

import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.enums.MerchantChangeType;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户变更流水领域对象（数据载体）：创建 / 更新先落本流水，审核通过后再生效到 t_merchant。
 * <p>change content（name/contact/phone/email/feeRate/remark）为变更内容快照；
 * 业务规则（提交校验、审核迁移、生效编排）由领域服务 {@code MerchantService} 承载。</p>
 */
@Data
public class MerchantChangeRequestDo {

    /**
     * 主键（持久化层回填，不对外暴露）
     */
    private Long id;

    /**
     * 变更流水号，平台生成，全局唯一（C 前缀）
     */
    private String requestNo;

    /**
     * 商户编号：更新时为目标商户；创建时为空（审核通过时生成）
     */
    private Integer merchantNo;

    /**
     * 变更类型
     */
    private MerchantChangeType changeType;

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
     * 费率，万分比（变更内容）
     */
    private Integer feeRate;

    /**
     * 备注（变更内容）
     */
    private String remark;

    /**
     * 审核状态
     */
    private MerchantChangeStatus status;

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
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;
}
