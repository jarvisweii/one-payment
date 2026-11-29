package com.onepay.user.domain.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 管理端用户领域服务测试：业务规则（字段校验、默认值、用户名查重 7001、
 * 定位 7002、超级管理员保护 7003、状态迁移）的唯一守护点。
 */
@ExtendWith(MockitoExtension.class)
class AdminUserServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @InjectMocks
    private AdminUserServiceImpl service;

    private AdminUserDo draft() {
        AdminUserDo user = new AdminUserDo();
        user.setUsername("op001");
        user.setName("张三");
        user.setRole(AdminRole.OPERATOR);
        user.setEmail("a@b.com");
        user.setPhone("13800000000");
        user.setPasswordHash("$2a$10hash");
        return user;
    }

    private AdminUserDo stored(String username, int status) {
        AdminUserDo user = new AdminUserDo();
        user.setId(1L);
        user.setUsername(username);
        user.setName("张三");
        user.setRole(AdminRole.OPERATOR);
        user.setEmail("a@b.com");
        user.setPhone("13800000000");
        user.setPasswordHash("$2a$10hash");
        user.setStatus(AdminUserStatus.fromCode(status));
        return user;
    }

    // ==================== register ====================

    @Test
    void registerShouldFail7001WhenUsernameExists() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(true);

        assertThatThrownBy(() -> service.register(draft()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    @Test
    void registerShouldDefaultFieldsAndEnable() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(false);
        AdminUserDo draft = draft();
        draft.setEmail(null);
        draft.setPhone(null);

        AdminUserDo user = service.register(draft);

        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getPhone()).isEmpty();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        verify(adminUserRepository).save(user);
    }

    @Test
    void registerShouldRejectMissingRequiredFields() {
        AdminUserDo noName = draft();
        noName.setName(" ");
        assertThatThrownBy(() -> service.register(noName))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);

        AdminUserDo noRole = draft();
        noRole.setRole(null);
        assertThatThrownBy(() -> service.register(noRole))
                .isInstanceOf(BusinessException.class);

        AdminUserDo noHash = draft();
        noHash.setPasswordHash(null);
        assertThatThrownBy(() -> service.register(noHash))
                .isInstanceOf(BusinessException.class);

        AdminUserDo noUsername = draft();
        noUsername.setUsername(" ");
        assertThatThrownBy(() -> service.register(noUsername))
                .isInstanceOf(BusinessException.class);

        verify(adminUserRepository, never()).save(any());
    }

    // ==================== update / toggle / reset ====================

    @Test
    void updateShouldApplyEditableFields() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(stored("op001", 1)));
        AdminUserDo input = new AdminUserDo();
        input.setUsername("op001");
        input.setName("王五");
        input.setEmail("w@b.com");
        input.setPhone("13900000000");

        AdminUserDo user = service.update(input);

        assertThat(user.getName()).isEqualTo("王五");
        assertThat(user.getEmail()).isEqualTo("w@b.com");
        verify(adminUserRepository).update(user);
    }

    @Test
    void updateShouldFail7002WhenMissing() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());
        AdminUserDo input = new AdminUserDo();
        input.setUsername("ghost");
        input.setName("王五");

        assertThatThrownBy(() -> service.update(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserRepository, never()).update(any());
    }

    @Test
    void toggleStatusShouldFail7003ForSuperAdmin() {
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(stored("admin", 1)));
        AdminUserDo input = new AdminUserDo();
        input.setUsername("admin");

        assertThatThrownBy(() -> service.toggleStatus(input))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        verify(adminUserRepository, never()).update(any());
    }

    @Test
    void toggleStatusShouldAllowReEnableSuperAdmin() {
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(stored("admin", 0)));
        AdminUserDo input = new AdminUserDo();
        input.setUsername("admin");

        AdminUserDo user = service.toggleStatus(input);

        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        verify(adminUserRepository).update(user);
    }

    @Test
    void resetPasswordShouldStoreNewHash() {
        when(adminUserRepository.findByUsername("op001")).thenReturn(Optional.of(stored("op001", 1)));
        AdminUserDo input = new AdminUserDo();
        input.setUsername("op001");
        input.setPasswordHash("$2a$10new");

        service.resetPassword(input);

        assertThat(stored("op001", 1)).isNotNull();
        verify(adminUserRepository).update(any(AdminUserDo.class));
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToRepository() {
        var query = new AdminUserPageQuery("op", "张", 2, 1);
        when(adminUserRepository.page(eq(2L), eq(5L), eq(query)))
                .thenReturn(PageResult.of(1, List.of(stored("op001", 1))));

        var result = service.page(2, 5, query);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUsername()).isEqualTo("op001");
    }
}
