package com.onepay.merchant.service.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.common.enums.MerchantErrorCode;
import com.onepay.merchant.common.enums.MerchantStatus;
import com.onepay.merchant.domain.Merchant;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * 商户领域测试：不 mock、不连库，覆盖校验/默认值/状态迁移/非法迁移。
 */
class MerchantTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 25, 10, 0);

    private Merchant created() {
        return Merchant.create(202610251, "app_1234567890",
                "测试商户", "张三", "13800000000", "a@b.com", 60, "");
    }

    // ==================== create ====================

    @Test
    void createShouldInitWaitAuditAndDefaults() {
        Merchant m = created();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
        assertThat(m.getMerchantNo()).isEqualTo(202610251);
        assertThat(m.getAppId()).isEqualTo("app_1234567890");
        assertThat(m.getFeeRate()).isEqualTo(60);
    }

    @Test
    void createShouldDefaultEmailAndRemarkToEmpty() {
        Merchant m = Merchant.create(1, "app_1", "商户", "张三", "13800000000", null, 60, null);
        assertThat(m.getEmail()).isEmpty();
        assertThat(m.getRemark()).isEmpty();
    }

    @Test
    void createShouldRejectBlankRequiredFields() {
        assertThatThrownBy(() -> Merchant.create(null, "app_1", "商户", "张三", "138", null, 60, ""))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
        assertThatThrownBy(() -> Merchant.create(1, null, "商户", "张三", "138", null, 60, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Merchant.create(1, "app_1", " ", "张三", "138", null, 60, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Merchant.create(1, "app_1", "商户", null, "138", null, 60, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Merchant.create(1, "app_1", "商户", "张三", null, null, 60, ""))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createShouldRejectFeeRateOutOfRange() {
        assertThatThrownBy(() -> Merchant.create(1, "app_1", "商户", "张三", "138", null, -1, ""))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Merchant.create(1, "app_1", "商户", "张三", "138", null, 10001, ""))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== edit ====================

    @Test
    void editShouldUpdateEditableFieldsOnly() {
        Merchant m = created();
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
        Merchant m = created();
        assertThatThrownBy(() -> m.edit("新名称", "李四", "139", null, 20000, ""))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== audit ====================

    @Test
    void approveShouldEnableAndRecordAuditInfo() {
        Merchant m = created();
        m.approve("admin", NOW);
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(m.getAuditTime()).isEqualTo(NOW);
        assertThat(m.getAuditBy()).isEqualTo("admin");
    }

    @Test
    void rejectShouldMarkRejectedAndRecordAuditInfo() {
        Merchant m = created();
        m.reject("admin", NOW);
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        assertThat(m.getAuditTime()).isEqualTo(NOW);
    }

    @Test
    void reAuditShouldFail2002() {
        Merchant m = created();
        m.approve("admin", NOW);
        assertThatThrownBy(() -> m.reject("admin", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        Merchant rejected = created();
        rejected.reject("admin", NOW);
        assertThatThrownBy(() -> rejected.approve("admin", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleShouldSwitchBetweenEnabledAndDisabled() {
        Merchant m = created();
        m.approve("admin", NOW);
        m.toggleStatus();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        m.toggleStatus();
        assertThat(m.getStatus()).isEqualTo(MerchantStatus.ENABLED);
    }

    @Test
    void toggleShouldFail2002ForWaitAuditAndRejected() {
        Merchant waitAudit = created();
        assertThatThrownBy(waitAudit::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        Merchant rejected = created();
        rejected.reject("admin", NOW);
        assertThatThrownBy(rejected::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }
}
