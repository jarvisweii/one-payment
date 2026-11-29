package com.onepay.user.service.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.common.enums.AdminRole;
import com.onepay.user.common.enums.AdminUserStatus;
import com.onepay.user.common.enums.UserErrorCode;
import com.onepay.user.domain.AdminUser;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * AdminUser 领域测试：不 mock、不连库，覆盖创建校验/默认值/启停/超级管理员保护/改密。
 */
class AdminUserTest {

    private static final String HASH = "$2a$10abcdefghijklmnopqrstuvABCDEFGHIJKLMNOPQRSTUVWXYZ01234";

    private AdminUser create() {
        return AdminUser.create("op001", "张三", AdminRole.OPERATOR, "a@b.com", "13800000000", HASH);
    }

    // ==================== create ====================

    @Test
    void createShouldSetDefaultsAndValues() {
        AdminUser user = create();

        assertThat(user.getUsername()).isEqualTo("op001");
        assertThat(user.getName()).isEqualTo("张三");
        assertThat(user.getRole()).isEqualTo(AdminRole.OPERATOR);
        assertThat(user.getEmail()).isEqualTo("a@b.com");
        assertThat(user.getPhone()).isEqualTo("13800000000");
        assertThat(user.getPasswordHash()).isEqualTo(HASH);
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
        assertThat(user.getLastLoginAt()).isNull();
    }

    @Test
    void createShouldDefaultEmptyEmailAndPhone() {
        AdminUser user = AdminUser.create("op002", "李四", AdminRole.ADMIN, null, null, HASH);

        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getPhone()).isEmpty();
    }

    @Test
    void createShouldFailWhenUsernameBlank() {
        assertThatThrownBy(() -> AdminUser.create(" ", "张三", AdminRole.OPERATOR, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenNameBlank() {
        assertThatThrownBy(() -> AdminUser.create("op003", "", AdminRole.OPERATOR, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenRoleNull() {
        assertThatThrownBy(() -> AdminUser.create("op004", "张三", null, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenPasswordHashBlank() {
        assertThatThrownBy(() -> AdminUser.create("op005", "张三", AdminRole.OPERATOR, null, null, " "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== edit ====================

    @Test
    void editShouldChangeNameEmailPhoneOnly() {
        AdminUser user = create();
        user.edit("王五", null, "13900000000");

        assertThat(user.getName()).isEqualTo("王五");
        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getPhone()).isEqualTo("13900000000");
        // 不可变字段不变
        assertThat(user.getUsername()).isEqualTo("op001");
        assertThat(user.getRole()).isEqualTo(AdminRole.OPERATOR);
    }

    @Test
    void editShouldFailWhenNameBlank() {
        AdminUser user = create();
        assertThatThrownBy(() -> user.edit(" ", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipEnabledAndDisabled() {
        AdminUser user = create();
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.DISABLED);
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    @Test
    void toggleStatusShouldProtectSuperAdmin() {
        AdminUser user = AdminUser.create("admin", "超级管理员", AdminRole.ADMIN, null, null, HASH);

        assertThat(user.isSuperAdmin()).isTrue();
        assertThatThrownBy(user::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    @Test
    void toggleStatusShouldAllowReEnableSuperAdmin() {
        AdminUser user = AdminUser.restore(1L, "admin", "超级管理员", AdminRole.ADMIN,
                "", "", HASH, AdminUserStatus.DISABLED, LocalDateTime.now());

        // 已处于禁用态的超级管理员允许重新启用（不禁用即放行）
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    // ==================== changePassword ====================

    @Test
    void changePasswordShouldReplaceHash() {
        AdminUser user = create();
        String newHash = HASH + "-new";
        user.changePassword(newHash);
        assertThat(user.getPasswordHash()).isEqualTo(newHash);
    }

    @Test
    void changePasswordShouldFailWhenHashBlank() {
        AdminUser user = create();
        assertThatThrownBy(() -> user.changePassword(" "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }
}
