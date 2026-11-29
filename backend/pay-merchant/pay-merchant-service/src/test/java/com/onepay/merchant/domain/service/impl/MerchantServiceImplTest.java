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
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.enums.MerchantChangeType;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantChangeRequestRepository;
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
 * 商户领域服务测试：变更流水流（提交校验 / 单号生成 / 重复待审核拦截 / 审核生效与密钥生成）
 * 的唯一守护点。
 */
@ExtendWith(MockitoExtension.class)
class MerchantServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private MerchantChangeRequestRepository changeRequestRepository;

    @InjectMocks
    private MerchantServiceImpl service;

    private MerchantChangeRequestDo draftRequest() {
        MerchantChangeRequestDo request = new MerchantChangeRequestDo();
        request.setName("测试商户");
        request.setContact("张三");
        request.setPhone("13800000000");
        request.setEmail("a@b.com");
        request.setFeeRate(60);
        request.setRemark("");
        return request;
    }

    private MerchantChangeRequestDo pendingRequest(String requestNo, Integer merchantNo,
                                                   MerchantChangeType type) {
        MerchantChangeRequestDo request = draftRequest();
        request.setRequestNo(requestNo);
        request.setMerchantNo(merchantNo);
        request.setChangeType(type);
        request.setStatus(MerchantChangeStatus.PENDING);
        return request;
    }

    private MerchantDo stored(int merchantNo, int status) {
        MerchantDo merchant = new MerchantDo();
        merchant.setId(1L);
        merchant.setMerchantNo(merchantNo);
        merchant.setName("旧名称");
        merchant.setContact("张三");
        merchant.setPhone("13800000000");
        merchant.setEmail("a@b.com");
        merchant.setFeeRate(60);
        merchant.setStatus(MerchantStatus.fromCode(status));
        return merchant;
    }

    // ==================== submitCreate ====================

    @Test
    void submitCreateShouldGenerateRequestNoAndSavePending() {
        MerchantChangeRequestDo request = service.submitCreate(draftRequest());

        assertThat(request.getRequestNo()).startsWith("C").hasSize(21);
        assertThat(request.getChangeType()).isEqualTo(MerchantChangeType.CREATE);
        assertThat(request.getStatus()).isEqualTo(MerchantChangeStatus.PENDING);
        verify(changeRequestRepository).save(request);
    }

    @Test
    void submitCreateShouldNormalizeOptionalFields() {
        MerchantChangeRequestDo request = draftRequest();
        request.setEmail(null);
        request.setRemark(null);

        service.submitCreate(request);

        assertThat(request.getEmail()).isEmpty();
        assertThat(request.getRemark()).isEmpty();
    }

    @Test
    void submitCreateShouldRejectInvalidContent() {
        MerchantChangeRequestDo blankName = draftRequest();
        blankName.setName(" ");
        assertThatThrownBy(() -> service.submitCreate(blankName))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);

        MerchantChangeRequestDo badFee = draftRequest();
        badFee.setFeeRate(10001);
        assertThatThrownBy(() -> service.submitCreate(badFee))
                .isInstanceOf(BusinessException.class);

        verify(changeRequestRepository, never()).save(any());
    }

    // ==================== submitUpdate ====================

    @Test
    void submitUpdateShouldRejectWhenMerchantMissing() {
        when(merchantRepository.findByMerchantNo(999999999)).thenReturn(Optional.empty());
        MerchantChangeRequestDo request = draftRequest();
        request.setMerchantNo(999999999);

        assertThatThrownBy(() -> service.submitUpdate(request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
        verify(changeRequestRepository, never()).save(any());
    }

    @Test
    void submitUpdateShouldReject2006WhenPendingExists() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        when(changeRequestRepository.existsPendingByMerchantNo(202610251)).thenReturn(true);
        MerchantChangeRequestDo request = draftRequest();
        request.setMerchantNo(202610251);

        assertThatThrownBy(() -> service.submitUpdate(request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_PENDING_CHANGE_EXISTS);
        verify(changeRequestRepository, never()).save(any());
    }

    @Test
    void submitUpdateShouldSavePendingUpdateRequest() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        when(changeRequestRepository.existsPendingByMerchantNo(202610251)).thenReturn(false);
        MerchantChangeRequestDo request = draftRequest();
        request.setMerchantNo(202610251);

        service.submitUpdate(request);

        assertThat(request.getRequestNo()).startsWith("C").hasSize(21);
        assertThat(request.getChangeType()).isEqualTo(MerchantChangeType.UPDATE);
        assertThat(request.getStatus()).isEqualTo(MerchantChangeStatus.PENDING);
        verify(changeRequestRepository).save(request);
    }

    // ==================== auditChange ====================

    @Test
    void auditChangeApprovedCreateShouldRegisterMerchantAndGenerateKeyPairs() {
        when(changeRequestRepository.findByRequestNo("C20260101000000123456"))
                .thenReturn(Optional.of(pendingRequest("C20260101000000123456", null, MerchantChangeType.CREATE)));
        when(merchantRepository.findByMerchantNo(anyInt())).thenReturn(Optional.empty());

        MerchantChangeRequestDo result = service.auditChange("C20260101000000123456", true, "admin", null);

        assertThat(result.getStatus()).isEqualTo(MerchantChangeStatus.APPROVED);
        assertThat(result.getMerchantNo()).isPositive();
        // 生效：t_merchant 落库
        ArgumentCaptor<MerchantDo> merchantCaptor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantRepository).save(merchantCaptor.capture());
        assertThat(merchantCaptor.getValue().getName()).isEqualTo("测试商户");
        assertThat(merchantCaptor.getValue().getStatus()).isEqualTo(MerchantStatus.ENABLED);
        // 创建生效与密钥生成原子
        verify(merchantRepository, times(2)).saveKeyPair(any(MerchantKeyPairDo.class));
        verify(changeRequestRepository).update(result);
    }

    @Test
    void auditChangeApprovedUpdateShouldApplyContentToMerchant() {
        when(changeRequestRepository.findByRequestNo("C20260101000000123457"))
                .thenReturn(Optional.of(pendingRequest("C20260101000000123457", 202610251,
                        MerchantChangeType.UPDATE)));
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));

        MerchantChangeRequestDo result = service.auditChange("C20260101000000123457", true, "admin", null);

        assertThat(result.getStatus()).isEqualTo(MerchantChangeStatus.APPROVED);
        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantRepository).update(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("测试商户");
        // 更新生效不生成密钥对
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditChangeRejectedShouldOnlyRecordResult() {
        when(changeRequestRepository.findByRequestNo("C20260101000000123458"))
                .thenReturn(Optional.of(pendingRequest("C20260101000000123458", 202610251,
                        MerchantChangeType.UPDATE)));

        MerchantChangeRequestDo result = service.auditChange("C20260101000000123458", false, "admin",
                "资料不全");

        assertThat(result.getStatus()).isEqualTo(MerchantChangeStatus.REJECTED);
        assertThat(result.getAuditRemark()).isEqualTo("资料不全");
        verify(merchantRepository, never()).save(any(MerchantDo.class));
        verify(merchantRepository, never()).update(any(MerchantDo.class));
        verify(changeRequestRepository).update(result);
    }

    @Test
    void auditChangeShouldFail2005WhenAlreadyAudited() {
        MerchantChangeRequestDo audited = pendingRequest("C20260101000000123459", 202610251,
                MerchantChangeType.CREATE);
        audited.setStatus(MerchantChangeStatus.APPROVED);
        when(changeRequestRepository.findByRequestNo("C20260101000000123459")).thenReturn(Optional.of(audited));

        assertThatThrownBy(() -> service.auditChange("C20260101000000123459", true, "admin", null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_CHANGE_STATUS_ERROR);
        verify(changeRequestRepository, never()).update(any());
    }

    // ==================== require / page / keyContent / toggle ====================

    @Test
    void requireChangeRequestShouldFail2004WhenMissing() {
        when(changeRequestRepository.findByRequestNo("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireChangeRequest("NOPE"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_CHANGE_REQUEST_NOT_FOUND);
    }

    @Test
    void changeRequestsShouldDelegateToRepository() {
        when(changeRequestRepository.page(1, 10, MerchantChangeStatus.PENDING))
                .thenReturn(PageResult.of(1,
                        List.of(pendingRequest("C20260101000000123460", null, MerchantChangeType.CREATE))));

        var result = service.changeRequests(1, 10, MerchantChangeStatus.PENDING);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getStatus()).isEqualTo(MerchantChangeStatus.PENDING);
    }

    @Test
    void keyContentShouldReturnPublicOrPrivate() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 1)));
        MerchantKeyPairDo pair = new MerchantKeyPairDo();
        pair.setMerchantNo(202610251);
        pair.setType(MerchantKeyPairDo.TYPE_MERCHANT);
        pair.setPublicKey("PUB");
        pair.setPrivateKey("PRIV");
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT))
                .thenReturn(Optional.of(pair));

        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
        assertThat(service.keyContent(202610251, 1, "private")).isEqualTo("PRIV");
    }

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
    void toggleStatusShouldFail2002ForRejected() {
        when(merchantRepository.findByMerchantNo(202610251)).thenReturn(Optional.of(stored(202610251, 3)));
        MerchantDo input = new MerchantDo();
        input.setMerchantNo(202610251);

        assertThatThrownBy(() -> service.toggleStatus(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }
}
