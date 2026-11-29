package com.onepay.merchant.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onepay.common.exception.GlobalExceptionHandler;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.adapter.converter.MerchantChangeRequestVoConverterImpl;
import com.onepay.merchant.adapter.converter.MerchantDtoConverterImpl;
import com.onepay.merchant.adapter.converter.MerchantVoConverterImpl;
import com.onepay.merchant.app.MerchantAdminAppService;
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
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * MerchantAdminController standalone MockMvc 测试（adapter 层）：
 * 参数绑定 / 校验 1001、Cmd → Do 转换、Do → Vo 视图组装与密钥下载附件头。
 * <p>创建 / 更新走审核流：返回变更流水视图；审核经 change-requests 端点。</p>
 */
class MerchantAdminControllerTest {

    private MerchantAdminAppService merchantAdminAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        merchantAdminAppService = mock(MerchantAdminAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MerchantAdminController(merchantAdminAppService,
                new MerchantDtoConverterImpl(), new MerchantVoConverterImpl(),
                new MerchantChangeRequestVoConverterImpl()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MerchantDo merchantDo(int status) {
        MerchantDo merchant = new MerchantDo();
        merchant.setId(1L);
        merchant.setMerchantNo(202610251);
        merchant.setName("测试商户");
        merchant.setContact("张三");
        merchant.setPhone("13800000000");
        merchant.setEmail("a@b.com");
        merchant.setFeeRate(60);
        merchant.setStatus(MerchantStatus.fromCode(status));
        merchant.setRemark("");
        merchant.setAuditBy("");
        merchant.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return merchant;
    }

    private MerchantChangeRequestDo changeRequest(String requestNo, Integer merchantNo,
                                                  MerchantChangeType type, MerchantChangeStatus status) {
        MerchantChangeRequestDo request = new MerchantChangeRequestDo();
        request.setRequestNo(requestNo);
        request.setMerchantNo(merchantNo);
        request.setChangeType(type);
        request.setName("测试商户");
        request.setContact("张三");
        request.setPhone("13800000000");
        request.setEmail("a@b.com");
        request.setFeeRate(60);
        request.setRemark("");
        request.setStatus(status);
        request.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return request;
    }

    private MerchantKeyPairDo keyPair(String publicKey, String privateKey) {
        MerchantKeyPairDo keyPair = new MerchantKeyPairDo();
        keyPair.setMerchantNo(202610251);
        keyPair.setType(MerchantKeyPairDo.TYPE_MERCHANT);
        keyPair.setPublicKey(publicKey);
        keyPair.setPrivateKey(privateKey);
        return keyPair;
    }

    // ==================== 分页（已生效数据） ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(merchantAdminAppService.page(any(MerchantPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(merchantDo(0))));

        mockMvc.perform(get("/api/v1/admin/merchants")
                        .param("name", "测试")
                        .param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].merchantNo").value(202610251));
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/merchants").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }

    // ==================== 创建 / 更新申请 ====================

    @Test
    void createShouldReturnChangeRequestView() throws Exception {
        when(merchantAdminAppService.create(any(MerchantCreateCmd.class)))
                .thenReturn(changeRequest("C20260101000000123456", null,
                        MerchantChangeType.CREATE, MerchantChangeStatus.PENDING));

        mockMvc.perform(post("/api/v1/admin/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试商户","contact":"张三","phone":"13800000000",
                                 "email":"a@b.com","feeRate":60,"remark":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.requestNo").value("C20260101000000123456"))
                .andExpect(jsonPath("$.data.changeType").value(1))
                .andExpect(jsonPath("$.data.changeTypeDesc").value("创建"))
                .andExpect(jsonPath("$.data.statusDesc").value("待审核"));
    }

    @Test
    void createShouldFail1001WhenValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/admin/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","contact":"","phone":"13800000000","feeRate":20000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }

    @Test
    void updateShouldReturnChangeRequestView() throws Exception {
        when(merchantAdminAppService.update(any(MerchantUpdateCmd.class)))
                .thenReturn(changeRequest("C20260101000000123457", 202610251,
                        MerchantChangeType.UPDATE, MerchantChangeStatus.PENDING));

        mockMvc.perform(put("/api/v1/admin/merchants/202610251")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"新名称","contact":"李四","phone":"13900000000","feeRate":100}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.requestNo").value("C20260101000000123457"))
                .andExpect(jsonPath("$.data.merchantNo").value(202610251))
                .andExpect(jsonPath("$.data.changeTypeDesc").value("更新"));
    }

    // ==================== 变更流水：查询 / 审核 ====================

    @Test
    void changeRequestsShouldBindStatusFilterAndReturnPage() throws Exception {
        when(merchantAdminAppService.changeRequests(1, 10, MerchantChangeStatus.PENDING))
                .thenReturn(PageResult.of(1, List.of(changeRequest("C20260101000000123456", null,
                        MerchantChangeType.CREATE, MerchantChangeStatus.PENDING))));

        mockMvc.perform(get("/api/v1/admin/merchants/change-requests").param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].requestNo").value("C20260101000000123456"));

        ArgumentCaptor<MerchantChangeStatus> captor = ArgumentCaptor.forClass(MerchantChangeStatus.class);
        verify(merchantAdminAppService).changeRequests(eq(1), eq(10), captor.capture());
        assertThat(captor.getValue()).isEqualTo(MerchantChangeStatus.PENDING);
    }

    @Test
    void changeRequestDetailShouldReturnView() throws Exception {
        when(merchantAdminAppService.changeRequestDetail("C20260101000000123456"))
                .thenReturn(changeRequest("C20260101000000123456", null,
                        MerchantChangeType.CREATE, MerchantChangeStatus.PENDING));

        mockMvc.perform(get("/api/v1/admin/merchants/change-requests/C20260101000000123456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.requestNo").value("C20260101000000123456"));
    }

    @Test
    void auditChangeShouldReturnAuditedView() throws Exception {
        when(merchantAdminAppService.auditChange(any(MerchantChangeAuditCmd.class)))
                .thenReturn(changeRequest("C20260101000000123456", 202610251,
                        MerchantChangeType.CREATE, MerchantChangeStatus.APPROVED));

        mockMvc.perform(post("/api/v1/admin/merchants/change-requests/C20260101000000123456/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.statusDesc").value("已通过"))
                .andExpect(jsonPath("$.data.merchantNo").value(202610251));
    }

    @Test
    void auditChangeShouldFail1001WhenApprovedMissing() throws Exception {
        mockMvc.perform(post("/api/v1/admin/merchants/change-requests/C20260101000000123456/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }

    @Test
    void auditChangeCmdShouldCarryRequestNoAndRemark() throws Exception {
        when(merchantAdminAppService.auditChange(any(MerchantChangeAuditCmd.class)))
                .thenReturn(changeRequest("C20260101000000123456", null,
                        MerchantChangeType.CREATE, MerchantChangeStatus.REJECTED));

        mockMvc.perform(post("/api/v1/admin/merchants/change-requests/C20260101000000123456/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false,\"auditRemark\":\"资料不全\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusDesc").value("已拒绝"));

        ArgumentCaptor<MerchantChangeAuditCmd> captor =
                ArgumentCaptor.forClass(MerchantChangeAuditCmd.class);
        verify(merchantAdminAppService).auditChange(captor.capture());
        assertThat(captor.getValue().requestNo()).isEqualTo("C20260101000000123456");
        assertThat(captor.getValue().approved()).isFalse();
        assertThat(captor.getValue().auditRemark()).isEqualTo("资料不全");
    }

    // ==================== toggle / detail / 密钥下载 ====================

    @Test
    void toggleStatusShouldReturnApiResponse() throws Exception {
        when(merchantAdminAppService.toggleStatus(202610251)).thenReturn(merchantDo(2));

        mockMvc.perform(post("/api/v1/admin/merchants/202610251/toggle-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(2));
    }

    @Test
    void detailShouldReturnApiResponseWithKeyPairSummaryOnly() throws Exception {
        when(merchantAdminAppService.detail(202610251)).thenReturn(merchantDo(1));
        when(merchantAdminAppService.keyPairs(202610251)).thenReturn(List.of(keyPair("PUB", "SECRET-KEY")));

        mockMvc.perform(get("/api/v1/admin/merchants/202610251"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.keyPairs[0].publicKey").value("PUB"))
                .andExpect(jsonPath("$.data.keyPairs[0].hasPrivateKey").value(true))
                .andExpect(jsonPath("$.data.keyPairs[0].privateKey").doesNotExist())
                .andExpect(jsonPath("$.data.privateKey").doesNotExist());
    }

    @Test
    void downloadKeyShouldReturnTextAttachment() throws Exception {
        when(merchantAdminAppService.detail(202610251)).thenReturn(merchantDo(1));
        when(merchantAdminAppService.keyContent(202610251, MerchantKeyPairDo.TYPE_MERCHANT, "public"))
                .thenReturn("PUB-KEY-CONTENT");

        mockMvc.perform(get("/api/v1/admin/merchants/202610251/keys/1/download").param("part", "public"))
                .andExpect(status().isOk())
                .andExpect(content().string("PUB-KEY-CONTENT"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"202610251_1_public.txt\""));
    }

    @Test
    void downloadKeyShouldFail1001OnInvalidPart() throws Exception {
        mockMvc.perform(get("/api/v1/admin/merchants/202610251/keys/1/download").param("part", "other"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }
}
