package com.onepay.merchant.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 商户领域服务测试：业务规则（字段校验、默认值、编号生成、状态迁移、密钥生成）的唯一守护点。
 */
@ExtendWith(MockitoExtension.class)
class MerchantServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private MerchantServiceImpl service;

    private MerchantDo draft() {
        MerchantDo merchant = new MerchantDo();
        merchant.setName("测试商户");
        merchant.setContact("张三");
        merchant.setPhone("13800000000");
        merchant.setEmail("a@b.com");
        merchant.setFeeRate(60);
        merchant.setRemark("");
        return merchant;
    }

    private MerchantDo stored(int merchantNo, int status) {
        MerchantDo merchant = new MerchantDo();
        merchant.setId(1L);
        merchant.setMerchantNo(merchantNo);
        merchant.setName("测试商户");
        merchant.setContact("张三");
        merchant.setPhone("13800000000");
        merchant.setEmail("a@b.com");
        merchant.setFeeRate(60);
        merchant.setStatus(MerchantStatus.fromCode(status));
        merchant.setRemark("");
        return merchant;
    }

    // ==================== register ====================

    @Test
    void registerShouldGenerateMerchantNoWithCollisionRetryAndSave() {
        when(merchantRepository.findByMerchantNo(anyInt()))
                .thenReturn(Optional.of(stored(1, 1)))
                .thenReturn(Optional.empty());

        MerchantDo merchant = service.register(draft());

        assertThat(merchant.getMerchantNo()).isPositive();
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.WAIT_AUDIT);
        verify(merchantRepository).save(merchant);
    }

    @Test
    void registerShouldDefaultEmailAndRemarkToEmpty() {
        MerchantDo merchant = draft();
        merchant.setEmail(null);
        merchant.setRemark(null);

        MerchantDo saved = service.register(merchant);

        assertThat(saved.getEmail()).isEmpty();
        assertThat(saved.getRemark()).isEmpty();
    }

    @Test
    void registerShouldRejectInvalidRequiredFields() {
        MerchantDo blankName = draft();
        blankName.setName(" ");
        assertThatThrownBy(() -> service.register(blankName))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);

        MerchantDo noContact = draft();
        noContact.setContact(null);
        assertThatThrownBy(() -> service.register(noContact))
                .isInstanceOf(BusinessException.class);

        MerchantDo noPhone = draft();
        noPhone.setPhone(null);
        assertThatThrownBy(() -> service.register(noPhone))
                .isInstanceOf(BusinessException.class);

        verify(merchantRepository, never()).save(any());
    }

    @Test
    void registerShouldRejectFeeRateOutOfRange() {
        MerchantDo negative = draft();
        negative.setFeeRate(-1);
        assertThatThrownBy(() -> service.register(negative))
                .isInstanceOf(BusinessException.class);

        MerchantDo tooHigh = draft();
        tooHigh.setFeeRate(10001);
        assertThatThrownBy(() -> service.register(tooHigh))
                .isInstanceOf(BusinessException.class);

        verify(merchantRepository, never()).save(any());
    }

    // ==================== update ====================

    @Test
    void updateShouldLoadAndApplyEditableFieldsKeepingStatus() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 2)));
        MerchantDo input = draft();
        input.setMerchantNo(202610251);
        input.setName("新名称");
        input.setFeeRate(100);
        input.setRemark("改");

        MerchantDo merchant = service.update(input);

        assertThat(merchant.getName()).isEqualTo("新名称");
        assertThat(merchant.getFeeRate()).isEqualTo(100);
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantRepository).update(merchant);
    }

    @Test
    void updateShouldFail2001WhenMissing() {
        when(merchantRepository.findByMerchantNo(999999999)).thenReturn(Optional.empty());
        MerchantDo input = draft();
        input.setMerchantNo(999999999);

        assertThatThrownBy(() -> service.update(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }

    // ==================== audit ====================

    @Test
    void auditApprovedShouldEnableAndWriteTwoKeyPairRows() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 0)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);
        input.setStatus(MerchantStatus.ENABLED);
        input.setAuditBy("admin");

        MerchantDo merchant = service.audit(input);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        assertThat(merchant.getAuditBy()).isEqualTo("admin");
        assertThat(merchant.getAuditTime()).isNotNull();
        verify(merchantRepository).update(merchant);
        ArgumentCaptor<MerchantKeyPairDo> captor = ArgumentCaptor.forClass(MerchantKeyPairDo.class);
        verify(merchantRepository, times(2)).saveKeyPair(captor.capture());
        assertThat(captor.getAllValues()).extracting(MerchantKeyPairDo::getType)
                .containsExactly(MerchantKeyPairDo.TYPE_MERCHANT, MerchantKeyPairDo.TYPE_PLATFORM);
    }

    @Test
    void auditRejectedShouldRejectWithoutKeyPairs() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 0)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);
        input.setStatus(MerchantStatus.REJECTED);

        MerchantDo merchant = service.audit(input);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);
        input.setStatus(MerchantStatus.ENABLED);

        assertThatThrownBy(() -> service.audit(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldRejectIllegalTargetStatus() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 0)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);
        input.setStatus(MerchantStatus.DISABLED);

        assertThatThrownBy(() -> service.audit(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== toggle ====================

    @Test
    void toggleStatusShouldSwitchEnabledToDisabled() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);

        MerchantDo merchant = service.toggleStatus(input);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantRepository).update(merchant);
    }

    @Test
    void toggleStatusShouldFail2002ForWaitAudit() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 0)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);

        assertThatThrownBy(() -> service.toggleStatus(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== keyContent / page ====================

    @Test
    void keyContentShouldReturnPublicOrPrivate() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        MerchantKeyPairDo pair = keyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT, "PUB", "PRIV");
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT))
                .thenReturn(Optional.of(pair));

        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
        assertThat(service.keyContent(202610251, 1, "private")).isEqualTo("PRIV");
    }

    @Test
    void keyContentShouldFail2003WhenMissing() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_PLATFORM))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.keyContent(202610251, 2, "public"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING);
    }

    @Test
    void pageShouldDelegateToRepository() {
        var query = new MerchantPageQuery("测试", 1, null, null);
        when(merchantRepository.page(2L, 5L, query))
                .thenReturn(PageResult.of(1, List.of(stored(202610251, 1))));

        var result = service.page(2, 5, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getMerchantNo()).isEqualTo(202610251);
    }

    private MerchantKeyPairDo keyPair(Integer merchantNo, int type, String publicKey, String privateKey) {
        MerchantKeyPairDo keyPair = new MerchantKeyPairDo();
        keyPair.setMerchantNo(merchantNo);
        keyPair.setType(type);
        keyPair.setPublicKey(publicKey);
        keyPair.setPrivateKey(privateKey);
        return keyPair;
    }
}
