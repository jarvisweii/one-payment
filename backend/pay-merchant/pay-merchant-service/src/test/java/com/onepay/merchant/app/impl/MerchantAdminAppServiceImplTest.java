package com.onepay.merchant.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.repository.PageResult;
import com.onepay.merchant.domain.service.MerchantService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 商户管理端应用服务测试（app 层）：验证对领域服务的委托与参数透传。
 * 业务实现（单号生成、审核编排、密钥生成）由领域服务测试覆盖。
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
                null, "", LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToDomainService() {
        var appQuery = new com.onepay.merchant.app.model.MerchantPageQuery(2, 5, "测试", 0, null, null);
        var domainQuery = new com.onepay.merchant.domain.repository.MerchantPageQuery(
                "测试", 0, null, null);
        when(merchantService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(merchant(202610251, 0))));

        var result = service.page(appQuery);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getMerchantNo()).isEqualTo(202610251);
        verify(merchantService).page(2, 5, domainQuery);
    }

    // ==================== create ====================

    @Test
    void createShouldDelegateCmdFieldsToDomainService() {
        MerchantDo created = merchant(202610251, 0);
        when(merchantService.create("测试商户", "张三", "13800000000", "a@b.com", 60, ""))
                .thenReturn(created);

        MerchantDo merchant = service.create(new MerchantCreateCmd(
                "测试商户", "张三", "13800000000", "a@b.com", 60, ""));

        assertThat(merchant).isSameAs(created);
        verify(merchantService).create("测试商户", "张三", "13800000000", "a@b.com", 60, "");
    }

    // ==================== audit ====================

    @Test
    void auditShouldPassMerchantNoAndApprovedWithDefaultAuditBy() {
        when(merchantService.audit(202610251, true, "admin")).thenReturn(merchant(202610251, 1));

        MerchantDo merchant = service.audit(new MerchantAuditCmd(202610251, true, "备注"));

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ENABLED);
        verify(merchantService).audit(202610251, true, "admin");
    }

    // ==================== update / toggle / detail ====================

    @Test
    void updateShouldDelegateCmdFieldsToDomainService() {
        when(merchantService.update(202610251, "新名称", "李四", "13900000000", "new@b.com", 100, "改"))
                .thenReturn(merchant(202610251, 2));

        MerchantDo merchant = service.update(new MerchantUpdateCmd(
                202610251, "新名称", "李四", "13900000000", "new@b.com", 100, "改"));

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantService).update(202610251, "新名称", "李四", "13900000000", "new@b.com", 100, "改");
    }

    @Test
    void toggleStatusShouldDelegateToDomainService() {
        when(merchantService.toggleStatus(202610251)).thenReturn(merchant(202610251, 2));

        assertThat(service.toggleStatus(202610251).getStatus()).isEqualTo(MerchantStatus.DISABLED);
        verify(merchantService).toggleStatus(202610251);
    }

    @Test
    void detailShouldDelegateToDomainService() {
        when(merchantService.requireByMerchantNo(202610251)).thenReturn(merchant(202610251, 1));

        assertThat(service.detail(202610251).getMerchantNo()).isEqualTo(202610251);
        verify(merchantService).requireByMerchantNo(202610251);
    }

    @Test
    void keyPairsShouldDelegateToDomainService() {
        when(merchantService.keyPairs(202610251)).thenReturn(List.of());

        assertThat(service.keyPairs(202610251)).isEmpty();
        verify(merchantService).keyPairs(202610251);
    }

    @Test
    void keyContentShouldDelegateToDomainService() {
        when(merchantService.keyContent(202610251, 1, "public")).thenReturn("PUB");

        assertThat(service.keyContent(202610251, 1, "public")).isEqualTo("PUB");
        verify(merchantService).keyContent(202610251, 1, "public");
    }
}
