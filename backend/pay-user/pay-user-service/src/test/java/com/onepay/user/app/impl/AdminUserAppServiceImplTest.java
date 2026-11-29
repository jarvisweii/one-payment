package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 管理端用户应用服务测试（app 层）：验证密码哈希与对领域服务的委托。
 * 业务实现（查重、定位、状态迁移）由领域服务测试覆盖。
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

    private AdminUserCreateCmd createCmd() {
        return new AdminUserCreateCmd("op001", "张三", AdminRole.OPERATOR.getCode(),
                "a@b.com", "13800000000", "secret123");
    }

    // ==================== page ====================

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.AdminUserPageQuery("op", "张", 2, 1);
        when(adminUserService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(user("op001", 1))));

        var result = service.page(new AdminUserPageQuery(2, 5, "op", "张", 2, 1));

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().get(0).getUsername()).isEqualTo("op001");
        verify(adminUserService).page(2, 5, domainQuery);
    }

    // ==================== create ====================

    @Test
    void createShouldHashPasswordAndDelegate() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.create("op001", "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10encoded")).thenReturn(user("op001", 1));

        AdminUserDo resp = service.create(createCmd());

        assertThat(resp.getUsername()).isEqualTo("op001");
        verify(adminUserService).create("op001", "张三", AdminRole.OPERATOR, "a@b.com",
                "13800000000", "$2a$10encoded");
    }

    @Test
    void createShouldPropagate7001FromDomainService() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.create("op001", "张三", AdminRole.OPERATOR, "a@b.com", "13800000000",
                "$2a$10encoded")).thenThrow(new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS));

        assertThatThrownBy(() -> service.create(createCmd()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
    }

    // ==================== update ====================

    @Test
    void updateShouldDelegateToDomainService() {
        when(adminUserService.update("op001", "王五", "w@b.com", "13900000000"))
                .thenReturn(user("op001", 1));

        var resp = service.update(new AdminUserUpdateCmd("op001", "王五", "w@b.com", "13900000000"));

        assertThat(resp.getUsername()).isEqualTo("op001");
        verify(adminUserService).update("op001", "王五", "w@b.com", "13900000000");
    }

    @Test
    void updateShouldPropagate7002FromDomainService() {
        when(adminUserService.update("ghost", "王五", "w@b.com", "13900000000"))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new AdminUserUpdateCmd("ghost", "王五", "w@b.com", "13900000000")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USER_NOT_FOUND);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldDelegateToDomainService() {
        when(adminUserService.toggleStatus("op001")).thenReturn(user("op001", 1));

        var resp = service.toggleStatus("op001");

        assertThat(resp.getUsername()).isEqualTo("op001");
        verify(adminUserService).toggleStatus("op001");
    }

    @Test
    void toggleStatusShouldPropagate7003FromDomainService() {
        when(adminUserService.toggleStatus("admin"))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_SUPER_PROTECTED));

        assertThatThrownBy(() -> service.toggleStatus("admin"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
    }

    // ==================== resetPassword ====================

    @Test
    void resetPasswordShouldHashAndDelegate() {
        when(passwordEncoder.encode("newpass1")).thenReturn("$2a$10newhash");

        service.resetPassword(new AdminUserResetPasswordCmd("op001", "newpass1"));

        verify(adminUserService).resetPassword("op001", "$2a$10newhash");
    }
}
