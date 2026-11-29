package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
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
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminUserAppServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserAppServiceImpl service;

    private AdminUserDo user(String username, int status) {
        return AdminUserDo.restore(1L, username, "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10hash", AdminUserStatus.fromCode(status), null,
                LocalDateTime.of(2026, 10, 25, 0, 0), null);
    }

    private AdminUserCreateCmd createCmd() {
        return new AdminUserCreateCmd("op001", "张三", AdminRole.OPERATOR.getCode(),
                "a@b.com", "13800000000", "secret123");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateFiltersToRepository() {
        when(adminUserRepository.page(eq(2L), eq(5L), any(AdminUserPageQuery.class)))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        var result = service.page(new com.onepay.user.app.model.AdminUserPageQuery(2, 5, "op", "张", 2, 1));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getRole().getDesc()).isEqualTo("运营");
        assertThat(result.records().get(0).getStatus().getDesc()).isEqualTo("启用");
        ArgumentCaptor<AdminUserPageQuery> captor = ArgumentCaptor.forClass(AdminUserPageQuery.class);
        verify(adminUserRepository).page(eq(2L), eq(5L), captor.capture());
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

        AdminUserDo resp = service.create(createCmd());

        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRole().getDesc()).isEqualTo("运营");
        assertThat(resp.getStatus().getDesc()).isEqualTo("启用");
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

        assertThatThrownBy(() -> service.create(createCmd()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    // ==================== update ====================

    @Test
    void updateShouldEditNameEmailPhoneAndKeepImmutableFields() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));

        var resp = service.update(new AdminUserUpdateCmd("op001", "王五", "w@b.com", "13900000000"));

        assertThat(resp.getName()).isEqualTo("王五");
        assertThat(resp.getUsername()).isEqualTo("op001");
        assertThat(resp.getRole().getCode()).isEqualTo(AdminRole.OPERATOR.getCode());
        verify(adminUserRepository).update(any(AdminUserDo.class));
    }

    @Test
    void updateShouldFail7002WhenNotFound() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(new AdminUserUpdateCmd("ghost", "王五", "w@b.com", "13900000000")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipToDisabled() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));

        var resp = service.toggleStatus("op001");

        assertThat(resp.getStatus().getDesc()).isEqualTo("禁用");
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

        service.resetPassword(new AdminUserResetPasswordCmd("op001", "newpass1"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserRepository).update(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10newhash");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("newpass1");
    }

    @Test
    void resetPasswordShouldFail7002WhenNotFound() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(new AdminUserResetPasswordCmd("ghost", "newpass1")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
        verify(passwordEncoder, never()).encode(any());
    }
}
