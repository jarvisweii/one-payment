package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.AdminUserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 管理端用户应用服务测试（app 层）：验证 Cmd → Do 组装、密码哈希、领域行为调度与委托。
 */
@ExtendWith(MockitoExtension.class)
class AdminUserAppServiceImplTest {

    @Mock
    private AdminUserService adminUserService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserAppServiceImpl service;

    private AdminUserDo user(String username, int status) {
        return AdminUserDo.restore(1L, username, "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10hash", AdminUserStatus.fromCode(status), null, null, null);
    }

    // ==================== create ====================

    @Test
    void createShouldHashAndAssembleDoThenRegister() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.register(any(AdminUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserDo result = service.create(new AdminUserCreateCmd("op001", "张三",
                AdminRole.OPERATOR.getCode(), "a@b.com", "13800000000", "secret123"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).register(captor.capture());
        AdminUserDo draft = captor.getValue();
        assertThat(draft.getUsername()).isEqualTo("op001");
        assertThat(draft.getPasswordHash()).isEqualTo("$2a$10encoded");
        assertThat(draft.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        assertThat(result).isSameAs(draft);
    }

    @Test
    void createShouldPropagate7001FromDomainService() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.register(any(AdminUserDo.class)))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS));

        assertThatThrownBy(() -> service.create(new AdminUserCreateCmd("op001", "张三",
                AdminRole.OPERATOR.getCode(), "a@b.com", "13800000000", "secret123")))
                .isInstanceOf(BusinessException.class);
    }

    // ==================== update / toggle / reset ====================

    @Test
    void updateShouldLoadEditAndDelegate() {
        when(adminUserService.requireByUsername("op001")).thenReturn(user("op001", 1));
        when(adminUserService.update(any(AdminUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = service.update(new AdminUserUpdateCmd("op001", "王五", "w@b.com", "13900000000"));

        assertThat(result.getName()).isEqualTo("王五");
        verify(adminUserService).update(result);
    }

    @Test
    void updateShouldPropagate7002FromDomainService() {
        when(adminUserService.requireByUsername("ghost"))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new AdminUserUpdateCmd("ghost", "王五", "w@b.com", "13900000000")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
        verify(adminUserService, never()).update(any());
    }

    @Test
    void toggleStatusShouldLoadToggleAndDelegate() {
        when(adminUserService.requireByUsername("op001")).thenReturn(user("op001", 1));
        when(adminUserService.toggleStatus(any(AdminUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = service.toggleStatus("op001");

        assertThat(result.getStatus()).isEqualTo(AdminUserStatus.DISABLED);
        verify(adminUserService).toggleStatus(result);
    }

    @Test
    void toggleStatusShouldPropagate7003FromDomainService() {
        AdminUserDo admin = user("admin", 1);
        when(adminUserService.requireByUsername("admin")).thenReturn(admin);

        assertThatThrownBy(() -> service.toggleStatus("admin"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
    }

    @Test
    void resetPasswordShouldHashLoadAndDelegate() {
        when(passwordEncoder.encode("newpass1")).thenReturn("$2a$10newhash");
        when(adminUserService.requireByUsername("op001")).thenReturn(user("op001", 1));

        service.resetPassword(new AdminUserResetPasswordCmd("op001", "newpass1"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).resetPassword(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10newhash");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("newpass1");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.AdminUserPageQuery("op", "张", 2, 1);
        when(adminUserService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        var result = service.page(new AdminUserPageQuery(2, 5, "op", "张", 2, 1));

        assertThat(result.total()).isEqualTo(1);
        verify(adminUserService).page(2, 5, domainQuery);
    }
}
