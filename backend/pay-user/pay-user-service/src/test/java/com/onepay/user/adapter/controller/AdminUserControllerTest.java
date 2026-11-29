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
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.app.AdminUserService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * AdminUserController standalone MockMvc 测试：
 * 绑定/校验 1001 与各端点 happy path。
 */
class AdminUserControllerTest {

    private AdminUserService adminUserService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        adminUserService = mock(AdminUserService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AdminUserController(adminUserService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AdminUserVo view(String username, int status) {
        return AdminUserVo.builder()
                .username(username)
                .username("op001")
                .name("张三")
                .role(2)
                .roleDesc("运营")
                .email("a@b.com")
                .phone("13800000000")
                .status(status)
                .statusDesc(status == 1 ? "启用" : "禁用")
                .createdAt(LocalDateTime.of(2026, 10, 25, 0, 0))
                .build();
    }

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(adminUserService.page(any(AdminUserPageQueryDto.class)))
                .thenReturn(Page.of(1, 10, 1L, List.of(view("op001", 1))));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("username", "op")
                        .param("name", "张")
                        .param("role", "2")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.totalPage").value(1))
                .andExpect(jsonPath("$.list[0].username").value("op001"));

        ArgumentCaptor<AdminUserPageQueryDto> captor = ArgumentCaptor.forClass(AdminUserPageQueryDto.class);
        verify(adminUserService).page(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("op");
        assertThat(captor.getValue().getRole()).isEqualTo(2);
        assertThat(captor.getValue().getStatus()).isEqualTo(1);
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(adminUserService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponse() throws Exception {
        when(adminUserService.create(any(AdminUserCreateReqDto.class))).thenReturn(view("op001", 1));

        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"op001","name":"张三","role":2,
                                 "email":"a@b.com","phone":"13800000000","password":"secret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.statusDesc").value("启用"));
    }

    @Test
    void createShouldFail1001WhenValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"","name":"","role":9,"password":"12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(adminUserService);
    }

    // ==================== update / toggle / reset-password ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(adminUserService.update(any(), any(AdminUserUpdateReqDto.class))).thenReturn(view("op001", 1));

        mockMvc.perform(put("/api/v1/admin/users/op001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"王五","email":"w@b.com","phone":"13900000000"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.username").value("op001"));
    }

    @Test
    void toggleStatusShouldReturnApiResponse() throws Exception {
        when(adminUserService.toggleStatus("op001")).thenReturn(view("op001", 0));

        mockMvc.perform(post("/api/v1/admin/users/op001/toggle-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(0));
    }

    @Test
    void resetPasswordShouldReturnApiResponseWithoutData() throws Exception {
        mockMvc.perform(post("/api/v1/admin/users/op001/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"newpass1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        ArgumentCaptor<AdminUserResetPasswordDto> captor =
                ArgumentCaptor.forClass(AdminUserResetPasswordDto.class);
        verify(adminUserService).resetPassword(any(), captor.capture());
        assertThat(captor.getValue().getNewPassword()).isEqualTo("newpass1");
    }

    @Test
    void resetPasswordShouldFail1001WhenPasswordTooShort() throws Exception {
        mockMvc.perform(post("/api/v1/admin/users/op001/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(adminUserService);
    }
}
