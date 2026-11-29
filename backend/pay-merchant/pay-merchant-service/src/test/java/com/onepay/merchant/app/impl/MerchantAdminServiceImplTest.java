package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.adapter.vo.MerchantKeyPairVo;
import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.app.converter.MerchantVoConverter;
import com.onepay.merchant.app.converter.MerchantVoConverterImpl;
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
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MerchantAdminServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private MerchantVoConverter dtoConverter = new MerchantVoConverterImpl();

    @InjectMocks
    private MerchantAdminServiceImpl service;

    private MerchantDo merchant(long id, int status) {
        return MerchantDo.restore(id, 202610251, "测试商户", "张三", "13800000000", "a@b.com",
                60, "app_1234567890", MerchantStatus.fromCode(status), "",
                null, "", LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private MerchantCreateReqDto createReq() {
        MerchantCreateReqDto req = new MerchantCreateReqDto();
        req.setName("测试商户");
        req.setContact("张三");
        req.setPhone("13800000000");
        req.setEmail("a@b.com");
        req.setFeeRate(60);
        req.setRemark("");
        return req;
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersAndMapRecords() {
        when(merchantRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(merchant(1L, 0))));

        MerchantPageQueryDto request = new MerchantPageQueryDto();
        request.setPage(2);
        request.setSize(5);
        request.setName("测试");
        request.setStatus(0);
        request.setCreatedAtFrom("2026-10-01 00:00:00");
        request.setCreatedAtTo("2026-10-31 23:59:59");

        var result = service.page(request);

        assertThat(result.getPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(5);
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getStatusDesc()).isEqualTo("待审核");
        ArgumentCaptor<MerchantPageQuery> captor = ArgumentCaptor.forClass(MerchantPageQuery.class);
        verify(merchantRepository).page(anyLong(), anyLong(), captor.capture());
        assertThat(captor.getValue().name()).isEqualTo("测试");
        assertThat(captor.getValue().status()).isZero();
        assertThat(captor.getValue().createdAtFrom()).isEqualTo(LocalDateTime.of(2026, 10, 1, 0, 0));
        assertThat(captor.getValue().createdAtTo()).isEqualTo(LocalDateTime.of(2026, 10, 31, 23, 59, 59));
    }

    // ==================== create ====================

    @Test
    void createShouldGenerateMerchantNoAndAppIdAndSave() {
        when(merchantRepository.existsByAppId(anyString())).thenReturn(false);

        MerchantVo resp = service.create(createReq());
        resp.setId(1L);

        assertThat(resp.getMerchantNo()).isBetween(1, 999_999_999);
        assertThat(resp.getAppId()).matches("app_\\d{10}");
        assertThat(resp.getStatus()).isZero();
        assertThat(resp.getStatusDesc()).isEqualTo("待审核");
    }

    // ==================== audit ====================

    @Test
    void auditApproveShouldWriteTwoKeyPairRowsAndEnable() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 0)));

        MerchantAuditReqDto req = new MerchantAuditReqDto();
        req.setApproved(true);

        MerchantVo resp = service.audit(1L, req);

        assertThat(resp.getStatus()).isEqualTo(1);
        assertThat(resp.getStatusDesc()).isEqualTo("启用");
        assertThat(resp.getAuditBy()).isEqualTo("admin");
        assertThat(resp.getAuditTime()).isNotNull();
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
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 0)));

        MerchantAuditReqDto req = new MerchantAuditReqDto();
        req.setApproved(false);
        req.setRemark("资料不全");

        MerchantVo resp = service.audit(1L, req);

        assertThat(resp.getStatus()).isEqualTo(3);
        assertThat(resp.getStatusDesc()).isEqualTo("审核拒绝");
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 1)));

        MerchantAuditReqDto req = new MerchantAuditReqDto();
        req.setApproved(true);

        assertThatThrownBy(() -> service.audit(1L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldSwitchEnabledToDisabled() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 1)));

        MerchantVo resp = service.toggleStatus(1L);

        assertThat(resp.getStatus()).isEqualTo(2);
        assertThat(resp.getStatusDesc()).isEqualTo("禁用");
    }

    @Test
    void toggleStatusShouldFail2002ForWaitAudit() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 0)));

        assertThatThrownBy(() -> service.toggleStatus(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== update ====================

    @Test
    void updateShouldEditEditableFieldsAndKeepStatus() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 2)));

        MerchantUpdateReqDto req = new MerchantUpdateReqDto();
        req.setName("新名称");
        req.setContact("李四");
        req.setPhone("13900000000");
        req.setEmail("new@b.com");
        req.setFeeRate(100);
        req.setRemark("改");

        MerchantVo resp = service.update(1L, req);

        assertThat(resp.getName()).isEqualTo("新名称");
        assertThat(resp.getFeeRate()).isEqualTo(100);
        assertThat(resp.getStatus()).isEqualTo(2);
    }

    @Test
    void updateShouldFail2001WhenMerchantMissing() {
        when(merchantRepository.findById(9L)).thenReturn(Optional.empty());
        MerchantUpdateReqDto req = new MerchantUpdateReqDto();
        req.setName("新名称");
        req.setContact("李四");
        req.setPhone("13900000000");
        req.setFeeRate(100);

        assertThatThrownBy(() -> service.update(9L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }

    // ==================== detail / keyContent ====================

    @Test
    void detailShouldIncludeKeyPairsWithoutPrivateKey() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 1)));
        MerchantKeyPairDo pair = MerchantKeyPairDo.restore(202610251, MerchantKeyPairDo.TYPE_MERCHANT,
                "PUB-KEY", "SECRET-KEY", null, null);
        when(merchantRepository.findKeyPairsByMerchantNo(202610251)).thenReturn(List.of(pair));

        MerchantVo resp = service.detail(1L);

        assertThat(resp.getKeyPairs()).hasSize(1);
        MerchantKeyPairVo dto = resp.getKeyPairs().get(0);
        assertThat(dto.getPublicKey()).isEqualTo("PUB-KEY");
        assertThat(dto.getHasPrivateKey()).isTrue();
        assertThat(String.valueOf(resp)).doesNotContain("SECRET-KEY");
    }

    @Test
    void keyContentShouldReturnPublicOrPrivate() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 1)));
        MerchantKeyPairDo pair = MerchantKeyPairDo.restore(202610251, MerchantKeyPairDo.TYPE_MERCHANT,
                "PUB", "PRIV", null, null);
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT))
                .thenReturn(Optional.of(pair));

        assertThat(service.keyContent(1L, 1, "public")).isEqualTo("PUB");
        assertThat(service.keyContent(1L, 1, "private")).isEqualTo("PRIV");
    }

    @Test
    void keyContentShouldFail2003WhenMissing() {
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(merchant(1L, 1)));
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairDo.TYPE_PLATFORM))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.keyContent(1L, 2, "public"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING);
    }

    @Test
    void keyContentShouldRejectInvalidTypeOrPart() {
        assertThatThrownBy(() -> service.keyContent(1L, 9, "public"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(com.onepay.common.exception.CommonErrorCode.PARAM_ERROR);
        assertThatThrownBy(() -> service.keyContent(1L, 1, "both"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void auditShouldFail2001WhenMerchantMissing() {
        when(merchantRepository.findById(7L)).thenReturn(Optional.empty());
        MerchantAuditReqDto req = new MerchantAuditReqDto();
        req.setApproved(true);
        assertThatThrownBy(() -> service.audit(7L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }
}
