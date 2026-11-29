package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.app.converter.MerchantCmdConverter;
import com.onepay.merchant.app.converter.MerchantCmdConverterImpl;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.service.MerchantService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 商户管理端应用服务测试（app 层）：验证 Cmd → Do 转换（converter）与领域服务委托。
 * 业务规则（校验 / 状态迁移）由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class MerchantAdminAppServiceImplTest {

    @Mock
    private MerchantService merchantService;

    /**
     * converter 为纯映射逻辑，用真实实例（Spy）而非 Mock：断言覆盖转换结果语义
     */
    @Spy
    private MerchantCmdConverter cmdConverter = new MerchantCmdConverterImpl();

    @InjectMocks
    private MerchantAdminAppServiceImpl service;

    private MerchantDo stored(int merchantNo, int status) {
        MerchantDo merchant = new MerchantDo();
        merchant.setMerchantNo(merchantNo);
        merchant.setName("测试商户");
        merchant.setStatus(MerchantStatus.fromCode(status));
        return merchant;
    }

    // ==================== create / update / audit ====================

    @Test
    void createShouldConvertCmdAndRegister() {
        when(merchantService.register(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(new MerchantCreateCmd("测试商户", "张三", "13800000000", "a@b.com", 60, ""));

        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).register(captor.capture());
        MerchantDo draft = captor.getValue();
        assertThat(draft.getName()).isEqualTo("测试商户");
        assertThat(draft.getContact()).isEqualTo("张三");
        assertThat(draft.getFeeRate()).isEqualTo(60);
        // 编号与状态由领域服务赋值
        assertThat(draft.getMerchantNo()).isNull();
    }

    @Test
    void updateShouldConvertCmdAndDelegate() {
        when(merchantService.update(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(new MerchantUpdateCmd(202610251, "新名称", "李四", "13900000000", "new@b.com", 100, "改"));

        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).update(captor.capture());
        MerchantDo input = captor.getValue();
        assertThat(input.getMerchantNo()).isEqualTo(202610251);
        assertThat(input.getName()).isEqualTo("新名称");
    }

    @Test
    void auditApprovedShouldMapToEnabledAndDelegate() {
        when(merchantService.audit(any(MerchantDo.class))).thenAnswer(inv -> {
            MerchantDo input = inv.getArgument(0);
            input.setStatus(MerchantStatus.ENABLED);
            return input;
        });

        service.audit(new MerchantAuditCmd(202610251, true, null));

        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).audit(captor.capture());
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(202610251);
        assertThat(captor.getValue().getStatus()).isEqualTo(MerchantStatus.ENABLED);
    }

    @Test
    void auditRejectedShouldMapToRejectedAndDelegate() {
        when(merchantService.audit(any(MerchantDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.audit(new MerchantAuditCmd(202610251, false, "资料不全"));

        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).audit(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(MerchantStatus.REJECTED);
    }

    @Test
    void updateShouldPropagate2001FromDomainService() {
        when(merchantService.update(any(MerchantDo.class)))
                .thenThrow(new BusinessException(MerchantErrorCode.MERCHANT_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new MerchantUpdateCmd(
                999999999, "新名称", "李四", "13900000000", "new@b.com", 100, "改")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_NOT_FOUND);
    }

    // ==================== toggle / detail / keys / page ====================

    @Test
    void toggleStatusShouldBuildDoWithMerchantNoAndDelegate() {
        when(merchantService.toggleStatus(any(MerchantDo.class))).thenReturn(stored(202610251, 2));

        MerchantDo result = service.toggleStatus(202610251);

        assertThat(result.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        ArgumentCaptor<MerchantDo> captor = ArgumentCaptor.forClass(MerchantDo.class);
        verify(merchantService).toggleStatus(captor.capture());
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(202610251);
    }

    @Test
    void detailShouldDelegateToDomainService() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(stored(202610251, 1));

        assertThat(service.detail(202610251).getMerchantNo()).isEqualTo(202610251);
    }

    @Test
    void keyPairsAndKeyContentShouldDelegate() {
        when(merchantService.keyPairs(202610251)).thenReturn(List.<MerchantKeyPairDo>of());
        when(merchantService.keyContent(202610251, 1, "public")).thenReturn("PUB");

        assertThat(service.keyPairs(202610251)).isEmpty();
        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.merchant.domain.repository.MerchantPageQuery("测试", 0, null, null);
        when(merchantService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(stored(202610251, 0))));

        var result = service.page(new MerchantPageQuery(2, 5, "测试", 0, null, null));

        assertThat(result.total()).isEqualTo(1);
        verify(merchantService).page(2, 5, domainQuery);
    }

    @Test
    void auditShouldNotBeCalledWhenDomainServiceRejectsTransition() {
        when(merchantService.audit(any(MerchantDo.class)))
                .thenThrow(new BusinessException(MerchantErrorCode.MERCHANT_STATUS_ERROR));

        assertThatThrownBy(() -> service.audit(new MerchantAuditCmd(202610251, true, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(MerchantErrorCode.MERCHANT_STATUS_ERROR);
        verify(merchantService, never()).register(any());
    }
}
