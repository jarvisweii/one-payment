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
import com.onepay.common.page.PageResult;
import com.onepay.user.adapter.converter.AdminUserDtoConverterImpl;
import com.onepay.user.adapter.converter.AdminUserVoConverterImpl;
import com.onepay.user.app.AdminUserAppService;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.model.AdminUserDo;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * AdminUserController standalone MockMvc 测试（adapter 层）：
 * 参数绑定 / 校验 1001、Dto→Cmd 转换、Do→Vo 视图组装。
 * <p>app 层 mock 返回领域对象 Do；converter 用编译期生成的真实 Impl。</p>
 */
class AdminUserControllerTest {

    private AdminUserAppService adminUserAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        adminUserAppService = mock(AdminUserAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AdminUserController(adminUserAppService,
                new AdminUserDtoConverterImpl(), new AdminUserVoConverterImpl()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AdminUserDo user(String username, int status) {
        AdminUserDo user = new AdminUserDo();
        user.setId(1L);
        user.setUsername(username);
        user.setName("张三");
        user.setRole(AdminRole.OPERATOR);
        user.setEmail("a@b.com");
        user.setPhone("13800000000");
        user.setPasswordHash("$2a$10hash");
        user.setStatus(AdminUserStatus.fromCode(status));
        user.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return user;
    }

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(adminUserAppService.page(any(AdminUserPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("username", "op")
                        .param("name", "张")
                        .param("role", "2")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].username").value("op001"));

        ArgumentCaptor<com.onepay.user.app.model.AdminUserPageQuery> captor =
                ArgumentCaptor.forClass(com.onepay.user.app.model.AdminUserPageQuery.class);
        verify(adminUserAppService).page(captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("op");
        assertThat(captor.getValue().role()).isEqualTo(2);
        assertThat(captor.getValue().status()).isEqualTo(1);
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(adminUserAppService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponse() throws Exception {
        when(adminUserAppService.create(any(AdminUserCreateCmd.class))).thenReturn(user("op001", 1));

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
        verifyNoInteractions(adminUserAppService);
    }

    // ==================== update / toggle / reset-password ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(adminUserAppService.update(any(AdminUserUpdateCmd.class))).thenReturn(user("op001", 1));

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
        when(adminUserAppService.toggleStatus("op001")).thenReturn(user("op001", 0));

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

        ArgumentCaptor<AdminUserResetPasswordCmd> captor =
                ArgumentCaptor.forClass(AdminUserResetPasswordCmd.class);
        verify(adminUserAppService).resetPassword(captor.capture());
        assertThat(captor.getValue().newPassword()).isEqualTo("newpass1");
        assertThat(captor.getValue().username()).isEqualTo("op001");
    }

    @Test
    void resetPasswordShouldFail1001WhenPasswordTooShort() throws Exception {
        mockMvc.perform(post("/api/v1/admin/users/op001/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(adminUserAppService);
    }
}
