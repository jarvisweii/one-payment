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
import com.onepay.user.adapter.converter.CustomerUserDtoConverterImpl;
import com.onepay.user.adapter.converter.CustomerUserVoConverterImpl;
import com.onepay.user.app.CustomerUserAppService;
import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.model.CustomerUserDo;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * CustomerUserController standalone MockMvc 测试（adapter 层）：
 * 参数绑定 / 校验 1001、Dto→Cmd 转换、Do→Vo 视图组装。
 * <p>app 层 mock 返回领域对象 Do；converter 用编译期生成的真实 Impl。</p>
 */
class CustomerUserControllerTest {

    private CustomerUserAppService customerUserAppService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        customerUserAppService = mock(CustomerUserAppService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerUserController(customerUserAppService,
                new CustomerUserDtoConverterImpl(), new CustomerUserVoConverterImpl()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private CustomerUserDo user(int userNo, int status) {
        CustomerUserDo user = new CustomerUserDo();
        user.setId(1L);
        user.setUserNo(userNo);
        user.setUsername("nick01");
        user.setName("张三");
        user.setPhone("13800000000");
        user.setEmail("a@b.com");
        user.setStatus(CustomerUserStatus.fromCode(status));
        user.setMerchantNo(100);
        user.setRemark("");
        user.setCreatedAt(LocalDateTime.of(2026, 10, 25, 0, 0));
        return user;
    }

    // ==================== 分页 ====================

    @Test
    void pageShouldBindFiltersAndReturnPageResponse() throws Exception {
        when(customerUserAppService.page(any(CustomerUserPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(user(123456789, 1))));

        mockMvc.perform(get("/api/v1/admin/customer-users")
                        .param("username", "nick")
                        .param("name", "张")
                        .param("status", "1")
                        .param("merchantNo", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.list[0].userNo").value(123456789));

        ArgumentCaptor<CustomerUserPageQuery> captor =
                ArgumentCaptor.forClass(CustomerUserPageQuery.class);
        verify(customerUserAppService).page(captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("nick");
        assertThat(captor.getValue().merchantNo()).isEqualTo(100);
    }

    @Test
    void pageShouldFail1001WhenPageSizeOverMax() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customer-users").param("size", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));
        verifyNoInteractions(customerUserAppService);
    }

    // ==================== create ====================

    @Test
    void createShouldReturnApiResponseWithGeneratedUserNo() throws Exception {
        when(customerUserAppService.create(any(CustomerUserCreateCmd.class))).thenReturn(user(123456789, 1));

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
        verifyNoInteractions(customerUserAppService);
    }

    // ==================== update / toggle ====================

    @Test
    void updateShouldReturnApiResponse() throws Exception {
        when(customerUserAppService.update(any(CustomerUserUpdateCmd.class))).thenReturn(user(123456789, 1));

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
        when(customerUserAppService.toggleStatus(123456789)).thenReturn(user(123456789, 0));

        mockMvc.perform(post("/api/v1/admin/customer-users/123456789/toggle-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(0));
    }
}
