package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.app.converter.AdminUserVoConverter;
import com.onepay.user.app.converter.AdminUserVoConverterImpl;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    /**
     * 转换器为纯映射逻辑，用真实实例（Spy）而非 Mock：service 断言覆盖映射结果语义
     */
    @Spy
    private AdminUserVoConverter dtoConverter = new AdminUserVoConverterImpl();

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserServiceImpl service;

    private AdminUserDo user(String username, int status) {
        return AdminUserDo.restore(1L, username, "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10hash", AdminUserStatus.fromCode(status), null,
                LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private AdminUserCreateReqDto createReq() {
        AdminUserCreateReqDto req = new AdminUserCreateReqDto();
        req.setUsername("op001");
        req.setName("张三");
        req.setRole(AdminRole.OPERATOR.getCode());
        req.setEmail("a@b.com");
        req.setPhone("13800000000");
        req.setPassword("secret123");
        return req;
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersAndMapRecords() {
        when(adminUserRepository.page(anyLong(), anyLong(), any()))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        AdminUserPageQueryDto request = new AdminUserPageQueryDto();
        request.setPage(2);
        request.setSize(5);
        request.setUsername("op");
        request.setName("张");
        request.setRole(AdminRole.OPERATOR.getCode());
        request.setStatus(1);

        var result = service.page(request);

        assertThat(result.getPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(5);
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getRoleDesc()).isEqualTo("运营");
        assertThat(result.getList().get(0).getStatusDesc()).isEqualTo("启用");
        ArgumentCaptor<AdminUserPageQuery> captor = ArgumentCaptor.forClass(AdminUserPageQuery.class);
        verify(adminUserRepository).page(anyLong(), anyLong(), captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("op");
        assertThat(captor.getValue().name()).isEqualTo("张");
        assertThat(captor.getValue().role()).isEqualTo(2);
        assertThat(captor.getValue().status()).isEqualTo(1);
    }

    // ==================== create ====================

    @Test
    void createShouldHashPasswordAndSave() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");

        AdminUserVo resp = service.create(createReq());

        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRoleDesc()).isEqualTo("运营");
        assertThat(resp.getStatusDesc()).isEqualTo("启用");
        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10encoded");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("secret123");
        assertThat(captor.getValue().getRole().getCode()).isEqualTo(AdminRole.OPERATOR.getCode());
        assertThat(captor.getValue().getStatus().getCode()).isEqualTo(AdminUserStatus.ENABLED.getCode());
    }

    @Test
    void createShouldFail7001WhenUsernameExists() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createReq()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    // ==================== update ====================

    @Test
    void updateShouldEditNameEmailPhoneAndKeepImmutableFields() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));

        var req = new AdminUserUpdateReqDto();
        req.setName("王五");
        req.setEmail("w@b.com");
        req.setPhone("13900000000");

        var resp = service.update("op001", req);

        assertThat(resp.getName()).isEqualTo("王五");
        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRole()).isEqualTo(AdminRole.OPERATOR.getCode());
        verify(adminUserRepository).update(any(AdminUserDo.class));
    }

    @Test
    void updateShouldFail7002WhenNotFound() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("ghost", new AdminUserUpdateReqDto()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipToDisabled() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));

        var resp = service.toggleStatus("op001");

        assertThat(resp.getStatusDesc()).isEqualTo("禁用");
        verify(adminUserRepository).update(any(AdminUserDo.class));
    }

    @Test
    void toggleStatusShouldFail7003ForSuperAdmin() {
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(user("admin", 1)));

        assertThatThrownBy(() -> service.toggleStatus("admin"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        verify(adminUserRepository, never()).update(any());
    }

    // ==================== resetPassword ====================

    @Test
    void resetPasswordShouldStoreHashedPassword() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));
        when(passwordEncoder.encode("newpass1")).thenReturn("$2a$10newhash");

        var req = new AdminUserResetPasswordDto();
        req.setNewPassword("newpass1");
        service.resetPassword("op001", req);

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserRepository).update(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10newhash");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("newpass1");
    }

    @Test
    void resetPasswordShouldFail7002WhenNotFound() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        var req = new AdminUserResetPasswordDto();
        req.setNewPassword("newpass1");
        assertThatThrownBy(() -> service.resetPassword("ghost", req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
        verify(passwordEncoder, never()).encode(anyString());
    }
}
