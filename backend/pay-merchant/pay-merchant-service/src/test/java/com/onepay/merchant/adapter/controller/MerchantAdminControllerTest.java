package com.onepay.merchant.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
import com.onepay.merchant.adapter.converter.MerchantDtoConverterImpl;
import com.onepay.merchant.adapter.converter.MerchantVoConverterImpl;
import com.onepay.merchant.app.MerchantAdminAppService;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantStatus;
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
 * 参数绑定 / 校验 1001、Dto→Cmd 转换、Do→Vo 视图组装与密钥下载附件头。
 * <p>app 层 mock 返回领域对象 Do；converter 用编译期生成的真实 Impl。</p>
 */
class MerchantAdminControllerTest {

    private MerchantAdminAppService merchantAdminAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        merchantAdminAppService = mock(MerchantAdminAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MerchantAdminController(merchantAdminAppService,
                new MerchantDtoConverterImpl(), new MerchantVoConverterImpl()))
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

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(merchantAdminAppService.page(any()))
                .thenReturn(PageResult.of(1, List.of(merchantDo(0))));

        mockMvc.perform(get("/api/v1/admin/merchants")
                        .param("name", "测试")
                        .param("status", "0")
                        .param("createdAtFrom", "2026-10-01 00:00:00")
                        .param("createdAtTo", "2026-10-31 23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].merchantNo").value(202610251));

        ArgumentCaptor<com.onepay.merchant.app.model.MerchantPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.merchant.app.model.MerchantPageQuery.class);
        verify(merchantAdminAppService).page(captor.capture());
        assertThat(captor.getValue().name()).isEqualTo("测试");
        assertThat(captor.getValue().status()).isZero();
        assertThat(captor.getValue().createdAtFrom()).isEqualTo(LocalDateTime.of(2026, 10, 1, 0, 0));
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/merchants").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponse() throws Exception {
        when(merchantAdminAppService.create(any(MerchantCreateCmd.class))).thenReturn(merchantDo(0));

        mockMvc.perform(post("/api/v1/admin/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试商户","contact":"张三","phone":"13800000000",
                                 "email":"a@b.com","feeRate":60,"remark":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(0))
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

    // ==================== update / audit / toggle / detail ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(merchantAdminAppService.update(any(MerchantUpdateCmd.class)))
                .thenReturn(merchantDo(0));

        mockMvc.perform(put("/api/v1/admin/merchants/202610251")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"新名称","contact":"李四","phone":"13900000000","feeRate":100}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.merchantNo").value(202610251));
    }

    @Test
    void auditShouldReturnApiResponse() throws Exception {
        when(merchantAdminAppService.audit(any(MerchantAuditCmd.class)))
                .thenReturn(merchantDo(1));

        mockMvc.perform(post("/api/v1/admin/merchants/202610251/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(1));

        ArgumentCaptor<MerchantAuditCmd> captor = ArgumentCaptor.forClass(MerchantAuditCmd.class);
        verify(merchantAdminAppService).audit(captor.capture());
        assertThat(captor.getValue().approved()).isTrue();
        assertThat(captor.getValue().merchantNo()).isEqualTo(202610251);
    }

    @Test
    void auditShouldFail1001WhenApprovedMissing() throws Exception {
        mockMvc.perform(post("/api/v1/admin/merchants/202610251/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminAppService);
    }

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
        when(merchantAdminAppService.keyPairs(202610251)).thenReturn(List.of(
                keyPair(202610251, MerchantKeyPairDo.TYPE_MERCHANT, "PUB", "SECRET-KEY")));

        mockMvc.perform(get("/api/v1/admin/merchants/202610251"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.keyPairs[0].publicKey").value("PUB"))
                .andExpect(jsonPath("$.data.keyPairs[0].hasPrivateKey").value(true))
                .andExpect(jsonPath("$.data.keyPairs[0].privateKey").doesNotExist())
                .andExpect(jsonPath("$.data.privateKey").doesNotExist());
    }

    // ==================== 密钥下载 ====================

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

    private MerchantKeyPairDo keyPair(Integer merchantNo, int type, String publicKey, String privateKey) {
        MerchantKeyPairDo keyPair = new MerchantKeyPairDo();
        keyPair.setMerchantNo(merchantNo);
        keyPair.setType(type);
        keyPair.setPublicKey(publicKey);
        keyPair.setPrivateKey(privateKey);
        return keyPair;
    }
}
