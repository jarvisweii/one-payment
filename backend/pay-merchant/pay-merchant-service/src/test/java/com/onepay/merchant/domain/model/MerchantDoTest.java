package com.onepay.merchant.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * 商户领域测试：不 mock、不连库，覆盖校验/默认值/状态迁移/非法迁移。
 */
class MerchantDoTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 25, 10, 0);

    private MerchantDo created() {
        MerchantDo merchant = MerchantDo.create(
                "测试商户", "张三", "13800000000", "a@b.com", 60, "");
        merchant.assignMerchantNo(202610251);
        return merchant;
    }

    // ==================== create ====================

    @Test
    void createShouldInitWaitAuditAndDefaults() {
        MerchantDo m = created();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
        assertThat(m.getMerchantNo()).isEqualTo(202610251);
        assertThat(m.getFeeRate()).isEqualTo(60);
    }

    @Test
    void createDraftShouldLeaveMerchantNoNullUntilAssigned() {
        MerchantDo draft = MerchantDo.create("商户", "张三", "13800000000", null, 60, null);
        assertThat(draft.getMerchantNo()).isNull();

        draft.assignMerchantNo(123456789);
        assertThat(draft.getMerchantNo()).isEqualTo(123456789);
    }

    @Test
    void assignMerchantNoShouldRejectNull() {
        MerchantDo draft = MerchantDo.create("商户", "张三", "13800000000", null, 60, null);
        assertThatThrownBy(() -> draft.assignMerchantNo(null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldDefaultEmailAndRemarkToEmpty() {
        MerchantDo m = MerchantDo.create("商户", "张三", "13800000000", null, 60, null);
        assertThat(m.getEmail()).isEmpty();
        assertThat(m.getRemark()).isEmpty();
    }

    @Test
    void createShouldRejectBlankRequiredFields() {
        assertThatThrownBy(() -> MerchantDo.create(" ", "张三", "138", null, 60, ""))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
        assertThatThrownBy(() -> MerchantDo.create(" ", "张三", "138", null, 60, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> MerchantDo.create("商户", null, "138", null, 60, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> MerchantDo.create("商户", "张三", null, null, 60, ""))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectFeeRateOutOfRange() {
        assertThatThrownBy(() -> MerchantDo.create("商户", "张三", "138", null, -1, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> MerchantDo.create("商户", "张三", "138", null, 10001, ""))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== edit ====================

    @Test
    void editShouldUpdateEditableFieldsOnly() {
        MerchantDo m = created();
        m.edit("新名称", "李四", "13900000000", "new@b.com", 100, "已修改");
        assertThat(m.getName()).isEqualTo("新名称");
        assertThat(m.getContact()).isEqualTo("李四");
        assertThat(m.getPhone()).isEqualTo("13900000000");
        assertThat(m.getEmail()).isEqualTo("new@b.com");
        assertThat(m.getFeeRate()).isEqualTo(100);
        assertThat(m.getRemark()).isEqualTo("已修改");
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
    }

    @Test
    void editShouldRejectInvalidFeeRate() {
        MerchantDo m = created();
        assertThatThrownBy(() -> m.edit("新名称", "李四", "139", null, 20000, ""))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== audit ====================

    @Test
    void approveShouldEnableAndRecordAuditInfo() {
        MerchantDo m = created();
        m.approve("admin", NOW);
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(m.getAuditTime()).isEqualTo(NOW);
        assertThat(m.getAuditBy()).isEqualTo("admin");
    }

    @Test
    void rejectShouldMarkRejectedAndRecordAuditInfo() {
        MerchantDo m = created();
        m.reject("admin", NOW);
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        assertThat(m.getAuditTime()).isEqualTo(NOW);
    }

    @Test
    void reAuditShouldFail2002() {
        MerchantDo m = created();
        m.approve("admin", NOW);
        assertThatThrownBy(() -> m.reject("admin", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        MerchantDo rejected = created();
        rejected.reject("admin", NOW);
        assertThatThrownBy(() -> rejected.approve("admin", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleShouldSwitchBetweenEnabledAndDisabled() {
        MerchantDo m = created();
        m.approve("admin", NOW);
        m.toggleStatus();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        m.toggleStatus();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.ENABLED);
    }

    @Test
    void toggleShouldFail2002ForWaitAuditAndRejected() {
        MerchantDo waitAudit = created();
        assertThatThrownBy(waitAudit::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        MerchantDo rejected = created();
        rejected.reject("admin", NOW);
        assertThatThrownBy(rejected::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }
}
