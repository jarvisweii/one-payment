package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.app.converter.MerchantCmdConverter;
import com.onepay.merchant.app.converter.MerchantCmdConverterImpl;
import com.onepay.merchant.app.model.MerchantChangeAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.enums.MerchantChangeType;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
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
 * 商户管理端应用服务测试（app 层）：验证 Cmd → 变更流水 Do 转换（converter）与领域服务委托。
 * 业务规则（校验 / 生效编排 / 密钥生成）由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class MerchantAdminAppServiceImplTest {

    @Mock
    private MerchantService merchantService;

    /**
     * converter 为纯映射逻辑，用真实实例（Spy）而非 Mock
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

    private MerchantChangeRequestDo pendingRequest(String requestNo) {
        MerchantChangeRequestDo request = new MerchantChangeRequestDo();
        request.setRequestNo(requestNo);
        request.setName("测试商户");
        request.setStatus(MerchantChangeStatus.PENDING);
        return request;
    }

    // ==================== create / update ====================

    @Test
    void createShouldConvertCmdToChangeRequestAndSubmit() {
        when(merchantService.submitCreate(any(MerchantChangeRequestDo.class)))
                .thenAnswer(inv -> {
                    MerchantChangeRequestDo request = inv.getArgument(0);
                    request.setRequestNo("C20260101000000123456");
                    return request;
                });

        var result = service.create(new MerchantCreateCmd(
                "测试商户", "张三", "13800000000", "a@b.com", 60, ""));

        ArgumentCaptor<MerchantChangeRequestDo> captor =
                ArgumentCaptor.forClass(MerchantChangeRequestDo.class);
        verify(merchantService).submitCreate(captor.capture());
        MerchantChangeRequestDo draft = captor.getValue();
        assertThat(draft.getName()).isEqualTo("测试商户");
        assertThat(draft.getChangeType()).isEqualTo(MerchantChangeType.CREATE);
        assertThat(draft.getStatus()).isNull(); // 状态由领域服务赋值
        assertThat(result.getRequestNo()).isEqualTo("C20260101000000123456");
    }

    @Test
    void updateShouldConvertCmdToChangeRequestWithMerchantNoAndSubmit() {
        when(merchantService.submitUpdate(any(MerchantChangeRequestDo.class)))
                .thenAnswer(inv -> {
                    MerchantChangeRequestDo request = inv.getArgument(0);
                    request.setRequestNo("C20260101000000123457");
                    return request;
                });

        service.update(new MerchantUpdateCmd(202610251, "新名称", "李四",
                "13900000000", "new@b.com", 100, "改"));

        ArgumentCaptor<MerchantChangeRequestDo> captor =
                ArgumentCaptor.forClass(MerchantChangeRequestDo.class);
        verify(merchantService).submitUpdate(captor.capture());
        MerchantChangeRequestDo draft = captor.getValue();
        assertThat(draft.getMerchantNo()).isEqualTo(202610251);
        assertThat(draft.getName()).isEqualTo("新名称");
        assertThat(draft.getChangeType()).isEqualTo(MerchantChangeType.UPDATE);
    }

    @Test
    void createShouldPropagateParamErrorFromDomainService() {
        when(merchantService.submitCreate(any(MerchantChangeRequestDo.class)))
                .thenThrow(new BusinessException(CommonErrorCode.PARAM_ERROR, "商户名称不能为空"));

        assertThatThrownBy(() -> service.create(new MerchantCreateCmd(
                " ", "张三", "13800000000", "a@b.com", 60, "")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== auditChange ====================

    @Test
    void auditChangeShouldDelegateWithCmdFields() {
        when(merchantService.auditChange("C20260101000000123456", true, "admin", "同意"))
                .thenReturn(pendingRequest("C20260101000000123456"));

        var result = service.auditChange(
                new MerchantChangeAuditCmd("C20260101000000123456", true, "同意"));

        assertThat(result.getRequestNo()).isEqualTo("C20260101000000123456");
        verify(merchantService).auditChange("C20260101000000123456", true, "admin", "同意");
    }

    // ==================== changeRequests / detail / toggle / keys / page ====================

    @Test
    void changeRequestsShouldDelegateToDomainService() {
        var status = MerchantChangeStatus.PENDING;
        when(merchantService.changeRequests(1, 10, status))
                .thenReturn(PageResult.of(1, List.of(pendingRequest("C20260101000000123456"))));

        var result = service.changeRequests(1, 10, status);

        assertThat(result.total()).isEqualTo(1);
        verify(merchantService).changeRequests(1, 10, status);
    }

    @Test
    void changeRequestDetailShouldDelegateToDomainService() {
        when(merchantService.requireChangeRequest("C20260101000000123456"))
                .thenReturn(pendingRequest("C20260101000000123456"));

        assertThat(service.changeRequestDetail("C20260101000000123456").getRequestNo())
                .isEqualTo("C20260101000000123456");
    }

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
}
