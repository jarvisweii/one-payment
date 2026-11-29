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
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
import com.onepay.merchant.domain.repository.PageResult;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 商户领域服务测试：mock 仓储，覆盖编号生成撞库重试、审核通过时的密钥对生成、
 * 定位失败 2001 与密钥缺失 2003。
 */
@ExtendWith(MockitoExtension.class)
class MerchantServiceImplTest {

    @Mock
    private MerchantRepository merchantRepository;

    @InjectMocks
    private MerchantServiceImpl service;

    private MerchantDo draft() {
        return MerchantDo.create("测试商户", "张三", "13800000000", "a@b.com", 60, "");
    }

    private MerchantDo merchant(int merchantNo, int status) {
        return MerchantDo.restore(1L, merchantNo, "测试商户", "张三", "13800000000", "a@b.com",
                60, MerchantStatus.fromCode(status), "",
                null, "", null, null);
    }

    // ==================== register ====================

    @Test
    void registerShouldGenerateMerchantNoWithCollisionRetryAndSave() {
        // 第一次撞库、第二次成功：领域服务必须重试生成
        when(merchantRepository.findByMerchantNo(anyInt()))
                .thenReturn(Optional.of(merchant(1, 1)))
                .thenReturn(Optional.empty());

        MerchantDo merchant = service.register(draft());

        assertThat(merchant.getMerchantNo()).isPositive();
        assertThat(merchant.getMerchantNo()).isLessThan(1_000_000_000);
        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantRepository).save(captor.capture());
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(merchant.getMerchantNo());
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldPersistGivenDomainObject() {
        MerchantDo merchant = merchant(202610251, 2);
        merchant.edit("新名称", "李四", "13900000000", "new@b.com", 100, "改");

        MerchantDo result = service.update(merchant);

        assertThat(result).isSameAs(merchant);
        verify(merchantRepository).update(merchant);
    }

    @Test
    void toggleStatusShouldPersistGivenDomainObject() {
        MerchantDo merchant = merchant(202610251, 1);
        merchant.toggleStatus();

        service.toggleStatus(merchant);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantRepository).update(merchant);
    }

    // ==================== audit ====================

    @Test
    void auditApprovedShouldPersistAndWriteTwoKeyPairRows() {
        MerchantDo merchant = merchant(202610251, 0);
        merchant.approve("admin", java.time.LocalDateTime.of(2026, 10, 25, 10, 0));

        service.audit(merchant);

        verify(merchantRepository).update(merchant);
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
    }

    @Test
    void auditRejectedShouldPersistWithoutKeyPairs() {
        MerchantDo merchant = merchant(202610251, 0);
        merchant.reject("admin", java.time.LocalDateTime.of(2026, 10, 25, 10, 0));

        service.audit(merchant);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.REJECTED);
        verify(merchantRepository).update(merchant);
        verify(merchantRepository, never()).saveKeyPair(any());
    }

    // ==================== require / keyContent / page ====================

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
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.keyContent(202610251, 1, "both"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void pageShouldDelegateToRepository() {
        var query = new MerchantPageQuery("测试", 1, null, null);
        when(merchantRepository.page(2L, 5L, query))
                .thenReturn(PageResult.of(1, List.of(merchant(202610251, 1))));

        var result = service.page(2, 5, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getMerchantNo()).isEqualTo(202610251);
    }
}
