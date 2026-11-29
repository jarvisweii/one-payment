package com.onepay.merchant.domain.model;

import com.onepay.merchant.domain.enums.MerchantStatus;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户领域对象（数据载体）：字段与业务列对应，状态使用领域枚举。
 * <p>业务规则（字段校验、默认值、状态迁移）由领域服务 {@code MerchantService} 承载，
 * 本类不再包含行为方法；层间转换统一由 MapStruct converter 完成。</p>
 */
@Data
public class MerchantDo {

    /**
     * 费率上限：10000 万分比（即 100%）
     */
    public static final int MAX_FEE_RATE = 10000;

    /**
     * 主键（持久化层回填，不对外暴露）
     */
    private Long id;

    /**
     * 商户编号，平台生成，全局唯一
     */
    private Integer merchantNo;

    /**
     * 商户名称
     */
    private String name;

    /**
     * 联系人
     */
    private String contact;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 费率，万分比（60=0.6%）
     */
    private Integer feeRate;

    /**
     * 商户状态
     */
    private MerchantStatus status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime updatedAt;
}
