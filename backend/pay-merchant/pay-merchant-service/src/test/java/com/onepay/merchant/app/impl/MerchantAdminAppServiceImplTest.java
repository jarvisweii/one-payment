package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantRepository;
import com.onepay.merchant.domain.repository.PageResult;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MerchantAdminAppServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private MerchantAdminAppServiceImpl service;

    private MerchantDo merchant(int merchantNo, int status) {
        return MerchantDo.restore(1L, merchantNo, "测试商户", "张三", "13800000000", "a@b.com",
                60, MerchantStatus.fromCode(status), "",
                null, "", LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private MerchantCreateCmd createCmd() {
        return new MerchantCreateCmd("测试商户", "张三", "13800000000", "a@b.com", 60, "");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersToRepository() {
        when(merchantRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(merchant(202610251, 0))));

        var result = service.page(new MerchantPageQuery(2, 5, "测试", 0,
                LocalDateTime.of(2026, 10, 1, 0, 0), LocalDateTime.of(2026, 10, 31, 23, 59, 59)));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        ArgumentCaptor<com.onepay.merchant.domain.repository.MerchantPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.merchant.domain.repository.MerchantPageQuery.class);
        verify(merchantRepository).page(eq(2L), eq(5L), captor.capture());
        assertThat(captor.getValue().name()).isEqualTo("测试");
        assertThat(captor.getValue().status()).isZero();
        assertThat(captor.getValue().createdAtFrom()).isEqualTo(LocalDateTime.of(2026, 10, 1, 0, 0));
        assertThat(captor.getValue().createdAtTo()).isEqualTo(LocalDateTime.of(2026, 10, 31, 23, 59, 59));
    }

    // ==================== create ====================

    @Test
    void createShouldGenerateMerchantNoAndSave() {
        MerchantDo merchant = service.create(createCmd());

        assertThat(merchant.getMerchantNo()).isBetween(1, 999_999_999);
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("测试商户");
    }

    // ==================== audit ====================

    @Test
    void auditApproveShouldWriteTwoKeyPairRowsAndEnable() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 0)));

        MerchantDo merchant = service.audit(new MerchantAuditCmd(202610251, true, null));

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(merchant.getAuditBy()).isEqualTo("admin");
        assertThat(merchant.getAuditTime()).isNotNull();
        ArgumentCaptor<MerchantKeyPairDo> captor = ArgumentCaptor.forClass(MerchantKeyPairDo.class);
        verify(merchantRepository, times(2)).saveKeyPair(captor.capture());
        List<MerchantKeyPairDo> rows = captor.getAllValues();
        assertThat(rows).extracting(MerchantKeyPairDo::getType)
                .containsExactly(MerchantKeyPairDo.TYPE_MERCHANT, MerchantKeyPairDo.TYPE_PLATFORM);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.getMerchantNo()).isEqualTo(202610251);
            assertThat(row.getPublicKey()).isNotBlank();
            assertThat(row.getPrivateKey()).isNotBlank();
        });
        verify(merchantRepository).update(any(MerchantDo.class));
    }

    @Test
    void auditRejectShouldNotWriteKeyPairs() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 0)));

        MerchantDo merchant = service.audit(new MerchantAuditCmd(202610251, false, "资料不全"));

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 1)));

        assertThatThrownBy(() -> service.audit(new MerchantAuditCmd(202610251, true, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldSwitchEnabledToDisabled() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 1)));

        MerchantDo merchant = service.toggleStatus(202610251);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
    }

    @Test
    void toggleStatusShouldFail2002ForWaitAudit() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 0)));

        assertThatThrownBy(() -> service.toggleStatus(202610251))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== update ====================

    @Test
    void updateShouldEditEditableFieldsAndKeepStatus() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 2)));

        MerchantDo merchant = service.update(new MerchantUpdateCmd(202610251, "新名称",
                "李四", "13900000000", "new@b.com", 100, "改"));

        assertThat(merchant.getName()).isEqualTo("新名称");
        assertThat(merchant.getFeeRate()).isEqualTo(100);
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
    }

    @Test
    void updateShouldFail2001WhenMerchantMissing() {
        when(merchantRepository.findByMerchantNo(999999999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(new MerchantUpdateCmd(999999999, "新名称",
                "李四", "13900000000", "new@b.com", 100, "改")))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }

    // ==================== detail / keyContent ====================

    @Test
    void keyContentShouldReturnPublicOrPrivate() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 1)));
        MerchantKeyPairDo pair = MerchantKeyPairDo.restore(202610251, MerchantKeyPairDo.TYPE_MERCHANT,
                "PUB", "PRIV", null, null);
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT))
                .thenReturn(Optional.of(pair));

        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
        assertThat(service.keyContent(202610251, 1, "private")).isEqualTo("PRIV");
    }

    @Test
    void keyContentShouldFail2003WhenMissing() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 1)));
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_PLATFORM))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.keyContent(202610251, 2, "public"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING);
    }

    @Test
    void keyContentShouldRejectInvalidTypeOrPart() {
        assertThatThrownBy(() -> service.keyContent(202610251, 9, "public"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(com.onepay.common.exception.CommonErrorCode.PARAM_ERROR);
        assertThatThrownBy(() -> service.keyContent(202610251, 1, "both"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void auditShouldFail2001WhenMerchantMissing() {
        when(merchantRepository.findByMerchantNo(999999998)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.audit(new MerchantAuditCmd(999999998, true, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }
}
