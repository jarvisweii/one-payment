package com.onepay.merchant.domain.model;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import java.time.LocalDateTime;

/**
 * 商户聚合根（充血领域模型）。
 * <p>纯 Java：手写必要 getter、无 setter；所有创建校验由静态工厂 {@link #create} 承载，
 * 所有状态迁移由行为方法承载，外部只能通过行为改变商户状态。</p>
 */
public class MerchantDo {

    /**
     * 费率上限：10000 万分比（即 100%）
     */
    public static final int MAX_FEE_RATE = 10000;

    private Long id;
    private Integer merchantNo;
    private String name;
    private String contact;
    private String phone;
    private String email;
    private Integer feeRate;
    private String appId;
    private MerchantStatus status;
    private String remark;
    private LocalDateTime auditTime;
    private String auditBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private MerchantDo() {
    }

    /**
     * 创建待审核商户：承载全部创建校验与默认值。
     * <p>merchant_no（平台生成的数字编号）与 app_id 由平台生成后传入（app 编排层生成）。</p>
     */
    public static MerchantDo create(Integer merchantNo, String appId, String name, String contact,
                                  String phone, String email, Integer feeRate, String remark) {
        if (merchantNo == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "merchantNo不能为空");
        }
        if (appId == null || appId.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "appId不能为空");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "商户名称不能为空");
        }
        if (contact == null || contact.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系人不能为空");
        }
        if (phone == null || phone.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系电话不能为空");
        }
        if (feeRate == null || feeRate < 0 || feeRate > MAX_FEE_RATE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "费率必须在0-10000万分比之间");
        }
        if (remark == null) {
            remark = "";
        }

        MerchantDo merchant = new MerchantDo();
        merchant.merchantNo = merchantNo;
        merchant.appId = appId;
        merchant.name = name;
        merchant.contact = contact;
        merchant.phone = phone;
        merchant.email = email == null ? "" : email;
        merchant.feeRate = feeRate;
        merchant.status = MerchantStatus.WAIT_AUDIT;
        merchant.remark = remark;
        return merchant;
    }

    /**
     * 编辑基础信息：name/contact/phone/email/feeRate/remark，状态不变。
     * <p>当前口径：编辑始终允许（含全部状态）；feeRate 校验同创建。</p>
     */
    public void edit(String name, String contact, String phone, String email, Integer feeRate, String remark) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "商户名称不能为空");
        }
        if (contact == null || contact.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系人不能为空");
        }
        if (phone == null || phone.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系电话不能为空");
        }
        if (feeRate == null || feeRate < 0 || feeRate > MAX_FEE_RATE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "费率必须在0-10000万分比之间");
        }
        this.name = name;
        this.contact = contact;
        this.phone = phone;
        this.email = email == null ? "" : email;
        this.feeRate = feeRate;
        this.remark = remark == null ? "" : remark;
    }

    /**
     * 审核通过：仅待审核状态可执行；置启用并记录审核时间/审核人。
     * <p>重复审核等非法迁移抛 2002。auditBy 暂取 "admin"（无登录体系）。</p>
     */
    public void approve(String auditBy, LocalDateTime auditTime) {
        requireAuditable();
        this.status = MerchantStatus.ENABLED;
        this.auditTime = auditTime;
        this.auditBy = auditBy;
    }

    /**
     * 审核拒绝：仅待审核状态可执行；置审核拒绝并记录审核时间/审核人。
     */
    public void reject(String auditBy, LocalDateTime auditTime) {
        requireAuditable();
        this.status = MerchantStatus.REJECTED;
        this.auditTime = auditTime;
        this.auditBy = auditBy;
    }

    /**
     * 启用/禁用切换：仅启用↔禁用；待审核/审核拒绝状态抛 2002。
     */
    public void toggleStatus() {
        if (!status.canToggle()) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_STATUS_ERROR,
                    "当前状态不允许启用/禁用切换: " + status.getDesc());
        }
        this.status = status == MerchantStatus.ENABLED ? MerchantStatus.DISABLED : MerchantStatus.ENABLED;
    }

    private void requireAuditable() {
        if (!status.canAudit()) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_STATUS_ERROR,
                    "当前状态不允许审核: " + status.getDesc());
        }
    }

    /**
     * 重构工厂：仅供持久化层重建领域对象，绕过创建校验。
     * <p>不做创建校验，所有字段（含 null）原样赋值；
     * 状态由调用方经 {@link MerchantStatus#fromCode(Integer)} 还原后传入。
     * createdAt/updatedAt 为读侧展示字段（响应视图需要），写侧由持久层维护。</p>
     */
    public static MerchantDo restore(Long id, Integer merchantNo, String name, String contact,
                                   String phone, String email, Integer feeRate, String appId,
                                   MerchantStatus status, String remark,
                                   LocalDateTime auditTime, String auditBy,
                                   LocalDateTime createdAt, LocalDateTime updatedAt) {
        MerchantDo merchant = new MerchantDo();
        merchant.id = id;
        merchant.merchantNo = merchantNo;
        merchant.name = name;
        merchant.contact = contact;
        merchant.phone = phone;
        merchant.email = email;
        merchant.feeRate = feeRate;
        merchant.appId = appId;
        merchant.status = status;
        merchant.remark = remark;
        merchant.auditTime = auditTime;
        merchant.auditBy = auditBy;
        merchant.createdAt = createdAt;
        merchant.updatedAt = updatedAt;
        return merchant;
    }

    /**
     * 仅供仓储实现回填持久化主键（insert 后 MyBatis-Plus 回填），业务代码不得调用。
     */
    public void assignId(Long id) {
        this.id = id;
    }

    // ==================== getter（无 setter） ====================

    public Long getId() {
        return id;
    }

    public Integer getMerchantNo() {
        return merchantNo;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public Integer getFeeRate() {
        return feeRate;
    }

    public String getAppId() {
        return appId;
    }

    public MerchantStatus getStatus() {
        return status;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public String getAuditBy() {
        return auditBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
