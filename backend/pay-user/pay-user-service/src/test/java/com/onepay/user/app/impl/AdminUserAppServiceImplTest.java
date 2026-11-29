package com.onepay.user.app.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.PageResult;
import com.onepay.user.app.converter.AdminUserCmdConverter;
import com.onepay.user.app.converter.AdminUserCmdConverterImpl;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.service.AdminUserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 管理端用户应用服务测试（app 层）：验证 Cmd → Do 转换（converter）、密码哈希与领域服务委托。
 * 业务规则由领域服务测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class AdminUserAppServiceImplTest {

    @Mock
    private AdminUserService adminUserService;

    @Mock
    private PasswordEncoder passwordEncoder;

    /**
     * converter 为纯映射逻辑，用真实实例（Spy）而非 Mock
     */
    @Spy
    private AdminUserCmdConverter cmdConverter = new AdminUserCmdConverterImpl();

    @InjectMocks
    private AdminUserAppServiceImpl service;

    private AdminUserDo stored(String username, int status) {
        AdminUserDo user = new AdminUserDo();
        user.setUsername(username);
        user.setName("张三");
        user.setRole(AdminRole.OPERATOR);
        user.setStatus(AdminUserStatus.fromCode(status));
        return user;
    }

    @Test
    void createShouldConvertCmdHashAndRegister() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.register(any(AdminUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(new AdminUserCreateCmd("op001", "张三", AdminRole.OPERATOR.getCode(),
                "a@b.com", "13800000000", "secret123"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).register(captor.capture());
        AdminUserDo draft = captor.getValue();
        assertThat(draft.getUsername()).isEqualTo("op001");
        assertThat(draft.getRole()).isEqualTo(AdminRole.OPERATOR);
        assertThat(draft.getPasswordHash()).isEqualTo("$2a$10encoded");
        assertThat(draft.getPasswordHash()).doesNotContain("secret123");
        // 状态由领域服务赋值
        assertThat(draft.getStatus()).isNull();
    }

    @Test
    void createShouldPropagate7001FromDomainService() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10encoded");
        when(adminUserService.register(any(AdminUserDo.class)))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS));

        assertThatThrownBy(() -> service.create(new AdminUserCreateCmd("op001", "张三",
                AdminRole.OPERATOR.getCode(), "a@b.com", "13800000000", "secret123")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_USERNAME_EXISTS);
    }

    @Test
    void updateShouldConvertCmdAndDelegate() {
        when(adminUserService.update(any(AdminUserDo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(new AdminUserUpdateCmd("op001", "王五", "w@b.com", "13900000000"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).update(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("op001");
        assertThat(captor.getValue().getName()).isEqualTo("王五");
    }

    @Test
    void updateShouldPropagate7002FromDomainService() {
        when(adminUserService.update(any(AdminUserDo.class)))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));

        assertThatThrownBy(() -> service.update(new AdminUserUpdateCmd("ghost", "王五", "w@b.com", "13900000000")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void toggleStatusShouldBuildDoWithUsernameAndDelegate() {
        when(adminUserService.toggleStatus(any(AdminUserDo.class))).thenReturn(stored("op001", 0));

        var result = service.toggleStatus("op001");

        assertThat(result.getStatus()).isEqualTo(AdminUserStatus.DISABLED);
        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).toggleStatus(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("op001");
    }

    @Test
    void resetPasswordShouldConvertHashAndDelegate() {
        when(passwordEncoder.encode("newpass1")).thenReturn("$2a$10newhash");

        service.resetPassword(new AdminUserResetPasswordCmd("op001", "newpass1"));

        ArgumentCaptor<AdminUserDo> captor = ArgumentCaptor.forClass(AdminUserDo.class);
        verify(adminUserService).resetPassword(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("op001");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10newhash");
        assertThat(captor.getValue().getPasswordHash()).doesNotContain("newpass1");
    }

    @Test
    void pageShouldDelegateToDomainService() {
        var domainQuery = new com.onepay.user.domain.repository.AdminUserPageQuery("op", "张", 2, 1);
        when(adminUserService.page(2, 5, domainQuery))
                .thenReturn(PageResult.of(1, List.of(stored("op001", 1))));

        var result = service.page(new AdminUserPageQuery(2, 5, "op", "张", 2, 1));

        assertThat(result.total()).isEqualTo(1);
        verify(adminUserService).page(2, 5, domainQuery);
    }

    @Test
    void toggleStatusShouldPropagate7003FromDomainService() {
        when(adminUserService.toggleStatus(any(AdminUserDo.class)))
                .thenThrow(new BusinessException(UserErrorCode.ADMIN_SUPER_PROTECTED));

        assertThatThrownBy(() -> service.toggleStatus("admin"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        verify(adminUserService, never()).update(any());
    }
}
