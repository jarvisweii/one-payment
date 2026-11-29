package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.repository.PageResult;
import com.onepay.merchant.domain.service.MerchantService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 商户管理端应用服务测试（app 层）：验证 Cmd → Do 组装、领域行为调度与
 * 领域服务委托。持久化与密钥生成细节由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class MerchantAdminAppServiceImplTest {

    @Mock
    private MerchantService merchantService;

    @InjectMocks
    private MerchantAdminAppServiceImpl service;

    private MerchantDo merchant(int merchantNo, int status) {
        return MerchantDo.restore(1L, merchantNo, "测试商户", "张三", "13800000000", "a@b.com",
                60, MerchantStatus.fromCode(status), "",
                null, "", null, null);
    }

    // ==================== create ====================

    @Test
    void createShouldAssembleDraftAndDelegateToRegister() {
        when(merchantService.register(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        MerchantDo merchant = service.create(new MerchantCreateCmd(
                "测试商户", "张三", "13800000000", "a@b.com", 60, ""));

        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).register(captor.capture());
        MerchantDo draft = captor.getValue();
        assertThat(draft.getName()).isEqualTo("测试商户");
        assertThat(draft.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
    }

    // ==================== update ====================

    @Test
    void updateShouldLoadEditAndDelegate() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 2));
        when(merchantService.update(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        MerchantDo result = service.update(new MerchantUpdateCmd(
                202610251, "新名称", "李四", "13900000000", "new@b.com", 100, "改"));

        assertThat(result.getName()).isEqualTo("新名称");
        assertThat(result.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantService).update(result);
    }

    @Test
    void updateShouldFail2001WhenMerchantMissing() {
        when(merchantService.requireByMerchantNo(999999999))
                .thenThrow(new BusinessException(MerchantErrorCode.MERCHANT_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new MerchantUpdateCmd(
                999999999, "新名称", "李四", "13900000000", "new@b.com", 100, "改")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
        verify(merchantService, never()).update(any());
    }

    // ==================== audit ====================

    @Test
    void auditApprovedShouldApproveThenDelegate() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 0));
        when(merchantService.audit(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        MerchantDo result = service.audit(new MerchantAuditCmd(202610251, true, null));

        assertThat(result.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(result.getAuditBy()).isEqualTo("admin");
        verify(merchantService).audit(result);
    }

    @Test
    void auditRejectedShouldRejectThenDelegate() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 0));
        when(merchantService.audit(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        MerchantDo result = service.audit(new MerchantAuditCmd(202610251, false, "资料不全"));

        assertThat(result.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        verify(merchantService).audit(result);
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 1));

        assertThatThrownBy(() -> service.audit(new MerchantAuditCmd(202610251, true, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantService, never()).audit(any());
    }

    // ==================== toggle / detail / keys ====================

    @Test
    void toggleStatusShouldToggleThenDelegate() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 1));
        when(merchantService.toggleStatus(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        MerchantDo result = service.toggleStatus(202610251);

        assertThat(result.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantService).toggleStatus(result);
    }

    @Test
    void toggleStatusShouldFail2002ForWaitAudit() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 0));

        assertThatThrownBy(() -> service.toggleStatus(202610251))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantService, never()).toggleStatus(any());
    }

    @Test
    void detailShouldDelegateToDomainService() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 1));

        assertThat(service.detail(202610251).getMerchantNo()).isEqualTo(202610251);
    }

    @Test
    void keyPairsAndKeyContentShouldDelegate() {
        when(merchantService.keyPairs(202610251)).thenReturn(List.of());
        when(merchantService.keyContent(202610251, 1, "public")).thenReturn("PUB");

        assertThat(service.keyPairs(202610251)).isEmpty();
        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.merchant.domain.repository.MerchantPageQuery("测试", 0, null, null);
        when(merchantService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(merchant(202610251, 0))));

        var result = service.page(new MerchantPageQuery(2, 5, "测试", 0, null, null));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getMerchantNo()).isEqualTo(202610251);
    }
}
