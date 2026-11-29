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
import com.onepay.common.page.Page;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.app.MerchantAdminService;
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
 * 绑定/校验 1001 与各端点 happy path（含密钥下载附件头）。
 */
class MerchantAdminControllerTest {

    private MerchantAdminService merchantAdminService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        merchantAdminService = mock(MerchantAdminService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MerchantAdminController(merchantAdminService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MerchantVo view(int merchantNo, int status) {
        return MerchantVo.builder()
                .merchantNo(merchantNo)
                .merchantNo(merchantNo)
                .name("测试商户")
                .contact("张三")
                .phone("13800000000")
                .email("a@b.com")
                .feeRate(60)
                .status(status)
                .statusDesc(status == 0 ? "待审核" : status == 1 ? "启用" : status == 2 ? "禁用" : "审核拒绝")
                .remark("")
                .createdAt(LocalDateTime.of(2026, 10, 25, 0, 0))
                .build();
    }

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(merchantAdminService.page(any(MerchantPageQueryDto.class)))
                .thenReturn(Page.of(1, 10, 1L, List.of(view(202610251, 0))));

        mockMvc.perform(get("/api/v1/admin/merchants")
                        .param("name", "测试")
                        .param("status", "0")
                        .param("createdAtFrom", "2026-10-01 00:00:00")
                        .param("createdAtTo", "2026-10-31 23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.totalPage").value(1))
                .andExpect(jsonPath("$.list[0].merchantNo").value(202610251));

        ArgumentCaptor<MerchantPageQueryDto> captor = ArgumentCaptor.forClass(MerchantPageQueryDto.class);
        verify(merchantAdminService).page(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("测试");
        assertThat(captor.getValue().getStatus()).isZero();
        assertThat(captor.getValue().getCreatedAtFrom()).isEqualTo("2026-10-01 00:00:00");
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/merchants").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponse() throws Exception {
        when(merchantAdminService.create(any(MerchantCreateReqDto.class))).thenReturn(view(202610251, 0));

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
        verifyNoInteractions(merchantAdminService);
    }

    // ==================== update / audit / toggle / detail ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(merchantAdminService.update(any(), any(MerchantUpdateReqDto.class))).thenReturn(view(202610251, 0));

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
        when(merchantAdminService.audit(any(), any(MerchantAuditReqDto.class))).thenReturn(view(202610251, 1));

        mockMvc.perform(post("/api/v1/admin/merchants/202610251/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(1));

        ArgumentCaptor<MerchantAuditReqDto> captor = ArgumentCaptor.forClass(MerchantAuditReqDto.class);
        verify(merchantAdminService).audit(any(), captor.capture());
        assertThat(captor.getValue().getApproved()).isTrue();
    }

    @Test
    void auditShouldFail1001WhenApprovedMissing() throws Exception {
        mockMvc.perform(post("/api/v1/admin/merchants/202610251/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(merchantAdminService);
    }

    @Test
    void toggleStatusShouldReturnApiResponse() throws Exception {
        when(merchantAdminService.toggleStatus(202610251)).thenReturn(view(202610251, 2));

        mockMvc.perform(post("/api/v1/admin/merchants/202610251/toggle-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(2));
    }

    @Test
    void detailShouldReturnApiResponseWithKeyPairSummaryOnly() throws Exception {
        MerchantVo resp = view(202610251, 1);
        resp.setKeyPairs(List.of(com.onepay.merchant.adapter.vo.MerchantKeyPairVo.builder()
                .type(MerchantKeyPairDo.TYPE_MERCHANT)
                .typeDesc("商户密钥对")
                .publicKey("PUB")
                .hasPrivateKey(true)
                .build()));
        when(merchantAdminService.detail(202610251)).thenReturn(resp);

        mockMvc.perform(get("/api/v1/admin/merchants/202610251"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.keyPairs[0].publicKey").value("PUB"))
                .andExpect(jsonPath("$.data.keyPairs[0].hasPrivateKey").value(true))
                .andExpect(jsonPath("$.data.keyPairs[0].privateKey").doesNotExist());
    }

    // ==================== 密钥下载 ====================

    @Test
    void downloadKeyShouldReturnTextAttachment() throws Exception {
        when(merchantAdminService.detail(202610251)).thenReturn(view(202610251, 1));
        when(merchantAdminService.keyContent(202610251, MerchantKeyPairDo.TYPE_MERCHANT, "public"))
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
        verifyNoInteractions(merchantAdminService);
    }
}
