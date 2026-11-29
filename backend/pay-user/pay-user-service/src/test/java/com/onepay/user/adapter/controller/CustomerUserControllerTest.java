package com.onepay.user.adapter.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onepay.common.exception.GlobalExceptionHandler;
import com.onepay.common.page.Page;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.adapter.vo.CustomerUserVo;
import com.onepay.user.app.CustomerUserService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * CustomerUserController standalone MockMvc 测试：
 * 绑定/校验 1001 与各端点 happy path。
 */
class CustomerUserControllerTest {

    private CustomerUserService customerUserService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        customerUserService = mock(CustomerUserService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerUserController(customerUserService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private CustomerUserVo view(int userNo, int status) {
        return CustomerUserVo.builder()
                .userNo(userNo)
                .userNo(123456789)
                .username("nick01")
                .name("张三")
                .phone("13800000000")
                .email("a@b.com")
                .status(status)
                .statusDesc(status == 1 ? "正常" : "冻结")
                .merchantNo(100)
                .remark("")
                .createdAt(LocalDateTime.of(2026, 10, 25, 0, 0))
                .build();
    }

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(customerUserService.page(any(CustomerUserPageQueryDto.class)))
                .thenReturn(Page.of(1, 10, 1L, List.of(view(123456789, 1))));

        mockMvc.perform(get("/api/v1/admin/customer-users")
                        .param("username", "nick")
                        .param("name", "张")
                        .param("status", "1")
                        .param("merchantNo", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].userNo").value(123456789));

        ArgumentCaptor<CustomerUserPageQueryDto> captor =
                ArgumentCaptor.forClass(CustomerUserPageQueryDto.class);
        verify(customerUserService).page(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("nick");
        assertThat(captor.getValue().getMerchantNo()).isEqualTo(100);
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customer-users").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(customerUserService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponseWithGeneratedUserNo() throws Exception {
        when(customerUserService.create(any(CustomerUserCreateReqDto.class))).thenReturn(view(123456789, 1));

        mockMvc.perform(post("/api/v1/admin/customer-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"nick01","name":"张三","phone":"13800000000",
                                 "email":"a@b.com","merchantNo":100,"remark":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.userNo").value(123456789))
                .andExpect(jsonPath("$.data.statusDesc").value("正常"));
    }

    @Test
    void createShouldFail1001WhenMerchantNoMissing() throws Exception {
        mockMvc.perform(post("/api/v1/admin/customer-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"nick01","name":"张三"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(customerUserService);
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(customerUserService.update(any(), any(CustomerUserUpdateReqDto.class))).thenReturn(view(123456789, 1));

        mockMvc.perform(put("/api/v1/admin/customer-users/123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"王五","phone":"13900000000","email":"w@b.com","remark":"新备注"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.userNo").value(123456789));
    }

    @Test
    void toggleStatusShouldReturnApiResponse() throws Exception {
        when(customerUserService.toggleStatus(123456789)).thenReturn(view(123456789, 0));

        mockMvc.perform(post("/api/v1/admin/customer-users/123456789/toggle-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(0));
    }
}
