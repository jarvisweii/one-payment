package com.onepay.merchant.service.admin.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.exception.BusinessException;
import com.onepay.merchant.common.enums.MerchantErrorCode;
import com.onepay.merchant.converter.MerchantDtoConverter;
import com.onepay.merchant.converter.MerchantDtoConverterImpl;
import com.onepay.merchant.converter.MerchantEntityConverter;
import com.onepay.merchant.converter.MerchantEntityConverterImpl;
import com.onepay.merchant.dto.MerchantAuditReqDTO;
import com.onepay.merchant.dto.MerchantCreateReqDTO;
import com.onepay.merchant.dto.MerchantKeyPairDTO;
import com.onepay.merchant.dto.MerchantPageQueryReqDTO;
import com.onepay.merchant.dto.MerchantRespDTO;
import com.onepay.merchant.dto.MerchantUpdateReqDTO;
import com.onepay.merchant.persistence.entity.MerchantEntity;
import com.onepay.merchant.persistence.entity.MerchantKeyPairEntity;
import com.onepay.merchant.persistence.repository.MerchantRepository;
import com.onepay.merchant.service.impl.MerchantAdminServiceImpl;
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
    private MerchantEntityConverter entityConverter = new MerchantEntityConverterImpl();

    @Spy
    private MerchantDtoConverter dtoConverter = new MerchantDtoConverterImpl();

    @InjectMocks
    private MerchantAdminServiceImpl service;

    private MerchantEntity entity(long id, int status) {
        MerchantEntity e = new MerchantEntity();
        e.setId(id);
        e.setMerchantNo(202610251);
        e.setName("测试商户");
        e.setContact("张三");
        e.setPhone("13800000000");
        e.setEmail("a@b.com");
        e.setFeeRate(60);
        e.setAppId("app_1234567890");
        e.setStatus(status);
        e.setAuditBy("");
        e.setRemark("");
        e.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return e;
    }

    private MerchantCreateReqDTO createReq() {
        MerchantCreateReqDTO req = new MerchantCreateReqDTO();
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
        Page<MerchantEntity> mpPage = new Page<>(2, 5);
        mpPage.setRecords(List.of(entity(1L, 0)));
        mpPage.setTotal(1);
        when(merchantRepository.page(anyLong(), anyLong(), any())).thenReturn(mpPage);

        MerchantPageQueryReqDTO request = new MerchantPageQueryReqDTO();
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
        ArgumentCaptor<com.onepay.merchant.persistence.repository.MerchantPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.merchant.persistence.repository.MerchantPageQuery.class);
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

        MerchantRespDTO resp = service.create(createReq());
        resp.setId(1L);

        assertThat(resp.getMerchantNo()).isBetween(1, 999_999_999);
        assertThat(resp.getAppId()).matches("app_\\d{10}");
        assertThat(resp.getStatus()).isZero();
        assertThat(resp.getStatusDesc()).isEqualTo("待审核");
    }

    // ==================== audit ====================

    @Test
    void auditApproveShouldWriteTwoKeyPairRowsAndEnable() {
        MerchantEntity e = entity(1L, 0);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        MerchantAuditReqDTO req = new MerchantAuditReqDTO();
        req.setApproved(true);

        MerchantRespDTO resp = service.audit(1L, req);

        assertThat(resp.getStatus()).isEqualTo(1);
        assertThat(resp.getStatusDesc()).isEqualTo("启用");
        assertThat(resp.getAuditBy()).isEqualTo("admin");
        assertThat(resp.getAuditTime()).isNotNull();
        ArgumentCaptor<MerchantKeyPairEntity> captor = ArgumentCaptor.forClass(MerchantKeyPairEntity.class);
        verify(merchantRepository, times(2)).saveKeyPair(captor.capture());
        List<MerchantKeyPairEntity> rows = captor.getAllValues();
        assertThat(rows).extracting(MerchantKeyPairEntity::getType)
                .containsExactly(MerchantKeyPairEntity.TYPE_MERCHANT, MerchantKeyPairEntity.TYPE_PLATFORM);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.getMerchantNo()).isEqualTo(202610251);
            assertThat(row.getPublicKey()).isNotBlank();
            assertThat(row.getPrivateKey()).isNotBlank();
        });
    }

    @Test
    void auditRejectShouldNotWriteKeyPairs() {
        MerchantEntity e = entity(1L, 0);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        MerchantAuditReqDTO req = new MerchantAuditReqDTO();
        req.setApproved(false);
        req.setRemark("资料不全");

        MerchantRespDTO resp = service.audit(1L, req);

        assertThat(resp.getStatus()).isEqualTo(3);
        assertThat(resp.getStatusDesc()).isEqualTo("审核拒绝");
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    @Test
    void auditShouldFail2002WhenReAuditingEnabledMerchant() {
        MerchantEntity e = entity(1L, 1);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        MerchantAuditReqDTO req = new MerchantAuditReqDTO();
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
        MerchantEntity e = entity(1L, 1);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        MerchantRespDTO resp = service.toggleStatus(1L);

        assertThat(resp.getStatus()).isEqualTo(2);
        assertThat(resp.getStatusDesc()).isEqualTo("禁用");
    }

    @Test
    void toggleStatusShouldFail2002ForWaitAudit() {
        MerchantEntity e = entity(1L, 0);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        assertThatThrownBy(() -> service.toggleStatus(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
    }

    // ==================== update ====================

    @Test
    void updateShouldEditEditableFieldsAndKeepStatus() {
        MerchantEntity e = entity(1L, 2);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));

        MerchantUpdateReqDTO req = new MerchantUpdateReqDTO();
        req.setName("新名称");
        req.setContact("李四");
        req.setPhone("13900000000");
        req.setEmail("new@b.com");
        req.setFeeRate(100);
        req.setRemark("改");

        MerchantRespDTO resp = service.update(1L, req);

        assertThat(resp.getName()).isEqualTo("新名称");
        assertThat(resp.getFeeRate()).isEqualTo(100);
        assertThat(resp.getStatus()).isEqualTo(2);
    }

    @Test
    void updateShouldFail2001WhenMerchantMissing() {
        when(merchantRepository.findById(9L)).thenReturn(Optional.empty());
        MerchantUpdateReqDTO req = new MerchantUpdateReqDTO();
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
        MerchantEntity e = entity(1L, 1);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));
        MerchantKeyPairEntity pair = new MerchantKeyPairEntity();
        pair.setMerchantNo(202610251);
        pair.setType(MerchantKeyPairEntity.TYPE_MERCHANT);
        pair.setPublicKey("PUB-KEY");
        pair.setPrivateKey("SECRET-KEY");
        when(merchantRepository.findKeyPairsByMerchantNo(202610251)).thenReturn(List.of(pair));

        MerchantRespDTO resp = service.detail(1L);

        assertThat(resp.getKeyPairs()).hasSize(1);
        MerchantKeyPairDTO dto = resp.getKeyPairs().get(0);
        assertThat(dto.getPublicKey()).isEqualTo("PUB-KEY");
        assertThat(dto.getHasPrivateKey()).isTrue();
        assertThat(String.valueOf(resp)).doesNotContain("SECRET-KEY");
    }

    @Test
    void keyContentShouldReturnPublicOrPrivate() {
        MerchantEntity e = entity(1L, 1);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));
        MerchantKeyPairEntity pair = new MerchantKeyPairEntity();
        pair.setMerchantNo(202610251);
        pair.setType(MerchantKeyPairEntity.TYPE_MERCHANT);
        pair.setPublicKey("PUB");
        pair.setPrivateKey("PRIV");
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairEntity.TYPE_MERCHANT))
                .thenReturn(Optional.of(pair));

        assertThat(service.keyContent(1L, 1, "public")).isEqualTo("PUB");
        assertThat(service.keyContent(1L, 1, "private")).isEqualTo("PRIV");
    }

    @Test
    void keyContentShouldFail2003WhenMissing() {
        MerchantEntity e = entity(1L, 1);
        when(merchantRepository.findById(1L)).thenReturn(Optional.of(e));
        when(merchantRepository.findKeyPair(202610251, MerchantKeyPairEntity.TYPE_PLATFORM))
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
        MerchantAuditReqDTO req = new MerchantAuditReqDTO();
        req.setApproved(true);
        assertThatThrownBy(() -> service.audit(7L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }
}
