package com.onepay.user.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 管理端用户领域服务测试：mock 仓储，覆盖用户名查重（7001）、定位（7002）、
 * 超级管理员保护（7003）与改密编排。
 */
@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @InjectMocks
    private AdminUserServiceImpl service;

    private AdminUserDo user(String username, int status) {
        return AdminUserDo.restore(1L, username, "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10hash", AdminUserStatus.fromCode(status), null, null, null);
    }

    // ==================== create ====================

    @Test
    void createShouldFail7001WhenUsernameExists() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(true);

        assertThatThrownBy(() -> service.create("op001", "张三", AdminRole.OPERATOR,
                "a@b.com", "13800000000", "$2a$10hash"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    @Test
    void createShouldSaveWithEnabledStatus() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(false);

        AdminUserDo resp = service.create("op001", "张三", AdminRole.OPERATOR,
                "a@b.com", "13800000000", "$2a$10hash");

        assertThat(resp.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserRepository).save(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("op001");
    }

    // ==================== update / toggle / reset ====================

    @Test
    void updateShouldFail7002WhenMissing() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("ghost", "王五", "w@b.com", "13900000000"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
    }

    @Test
    void updateShouldEditAndPersist() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(user("op001", 1)));

        AdminUserDo resp = service.update("op001", "王五", "w@b.com", "13900000000");

        assertThat(resp.getName()).isEqualTo("王五");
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

    @Test
    void resetPasswordShouldFail7002WhenMissing() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("ghost", "$2a$10new"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToRepository() {
        var query = new AdminUserPageQuery("op", "张", 2, 1);
        when(adminUserRepository.page(eq(2L), eq(5L), eq(query)))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        var result = service.page(2, 5, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUsername()).isEqualTo("op001");
    }
}
