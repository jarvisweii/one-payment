package com.onepay.merchant.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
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

/**
 * 商户领域服务测试：mock 仓储，覆盖业务实现
 * （单号生成撞库重试、领域工厂校验、审核密钥编排、定位失败 2001）。
 */
@ExtendWith(MockitoExtension.class)
class MerchantServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private MerchantServiceImpl service;

    private MerchantDo merchant(int merchantNo, int status) {
        return MerchantDo.restore(1L, merchantNo, "测试商户", "张三", "13800000000", "a@b.com",
                60, MerchantStatus.fromCode(status), "",
                null, "", LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    // ==================== create ====================

    @Test
    void createShouldGenerateMerchantNoWithCollisionRetryAndSave() {
        // 第一次撞库、第二次成功：编排层必须重试生成
        when(merchantRepository.findByMerchantNo(anyInt()))
                .thenReturn(Optional.of(merchant(1, 1)))
                .thenReturn(Optional.empty());

        MerchantDo merchant = service.create("测试商户", "张三", "13800000000", "a@b.com", 60, "");

        assertThat(merchant.getMerchantNo()).isPositive();
        assertThat(merchant.getMerchantNo()).isLessThan(1_000_000_000);
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("测试商户");
    }

    @Test
    void createShouldRejectInvalidFeeRate() {
        assertThatThrownBy(() -> service.create("商户", "张三", "138", null, 10001, ""))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
        verify(merchantRepository, never()).save(any());
    }

    // ==================== update ====================

    @Test
    void updateShouldEditEditableFieldsAndKeepStatus() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 2)));

        MerchantDo merchant = service.update(202610251, "新名称", "李四", "13900000000",
                "new@b.com", 100, "改");

        assertThat(merchant.getName()).isEqualTo("新名称");
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantRepository).update(any(MerchantDo.class));
    }

    // ==================== audit ====================

    @Test
    void auditApproveShouldWriteTwoKeyPairRowsAndEnable() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 0)));

        MerchantDo merchant = service.audit(202610251, true, "admin");

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(merchant.getAuditBy()).isEqualTo("admin");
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

        MerchantDo merchant = service.audit(202610251, false, "admin");

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        when(merchantRepository.findByMerchantNo(202610251))
                .thenReturn(Optional.of(merchant(202610251, 1)));

        assertThatThrownBy(() -> service.audit(202610251, true, "admin"))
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

    // ==================== require / keyContent ====================

    @Test
    void requireByMerchantNoShouldFail2001WhenMissing() {
        when(merchantRepository.findByMerchantNo(999999999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireByMerchantNo(999999999))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }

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
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
        assertThatThrownBy(() -> service.keyContent(202610251, 1, "both"))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToRepository() {
        when(merchantRepository.page(anyLong(), anyLong(), any(MerchantPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(merchant(202610251, 1))));

        var result = service.page(2, 5,
                new MerchantPageQuery("测试", 1, null, null));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getMerchantNo()).isEqualTo(202610251);
    }
}
