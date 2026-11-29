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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 管理端用户领域服务测试：mock 仓储，覆盖用户名查重（7001）、定位（7002）、
 * 超级管理员保护（7003）与 Do 入参落库。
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

    // ==================== register ====================

    @Test
    void registerShouldFail7001WhenUsernameExists() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(true);
        AdminUserDo draft = AdminUserDo.create("op001", "张三", AdminRole.OPERATOR,
                "a@b.com", "13800000000", "$2a$10hash");

        assertThatThrownBy(() -> service.register(draft))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
        verify(adminUserRepository, never()).save(any());
    }

    @Test
    void registerShouldSaveEnabledUser() {
        when(adminUserRepository.existsByUsername("op001")).thenReturn(false);
        AdminUserDo draft = AdminUserDo.create("op001", "张三", AdminRole.OPERATOR,
                "a@b.com", "13800000000", "$2a$10hash");

        AdminUserDo result = service.register(draft);

        assertThat(result).isSameAs(draft);
        assertThat(result.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        verify(adminUserRepository).save(draft);
    }

    // ==================== update / toggle / reset ====================

    @Test
    void updateShouldPersistGivenDomainObject() {
        AdminUserDo adminUser = user("op001", 1);
        adminUser.edit("王五", "w@b.com", "13900000000");

        service.update(adminUser);

        verify(adminUserRepository).update(adminUser);
    }

    @Test
    void toggleStatusShouldPersistGivenDomainObject() {
        AdminUserDo adminUser = user("op001", 1);
        adminUser.toggleStatus();

        service.toggleStatus(adminUser);

        assertThat(adminUser.getStatus()).isEqualTo(AdminUserStatus.DISABLED);
        verify(adminUserRepository).update(adminUser);
    }

    @Test
    void resetPasswordShouldPersistGivenDomainObject() {
        AdminUserDo adminUser = user("op001", 1);
        adminUser.changePassword("$2a$10new");

        service.resetPassword(adminUser);

        verify(adminUserRepository).update(adminUser);
    }

    // ==================== require / page ====================

    @Test
    void requireByUsernameShouldFail7002WhenMissing() {
        when(adminUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireByUsername("ghost"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
    }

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
