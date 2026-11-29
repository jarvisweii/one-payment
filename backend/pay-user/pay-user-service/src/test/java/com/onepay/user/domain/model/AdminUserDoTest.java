package com.onepay.user.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * AdminUserDo 领域测试：不 mock、不连库，覆盖创建校验/默认值/启停/超级管理员保护/改密。
 */
class AdminUserDoTest {

    private static final String HASH = "$2a$10abcdefghijklmnopqrstuvABCDEFGHIJKLMNOPQRSTUVWXYZ01234";

    private AdminUserDo create() {
        return AdminUserDo.create("op001", "张三", AdminRole.OPERATOR, "a@b.com", "13800000000", HASH);
    }

    // ==================== create ====================

    @Test
    void createShouldSetDefaultsAndValues() {
        AdminUserDo user = create();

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
        AdminUserDo user = AdminUserDo.create("op002", "李四", AdminRole.ADMIN, null, null, HASH);

        assertThat(user.getEmail()).isEmpty();
        assertThat(user.getPhone()).isEmpty();
    }

    @Test
    void createShouldFailWhenUsernameBlank() {
        assertThatThrownBy(() -> AdminUserDo.create(" ", "张三", AdminRole.OPERATOR, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenNameBlank() {
        assertThatThrownBy(() -> AdminUserDo.create("op003", "", AdminRole.OPERATOR, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenRoleNull() {
        assertThatThrownBy(() -> AdminUserDo.create("op004", "张三", null, null, null, HASH))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    @Test
    void createShouldFailWhenPasswordHashBlank() {
        assertThatThrownBy(() -> AdminUserDo.create("op005", "张三", AdminRole.OPERATOR, null, null, " "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== edit ====================

    @Test
    void editShouldChangeNameEmailPhoneOnly() {
        AdminUserDo user = create();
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
        AdminUserDo user = create();
        assertThatThrownBy(() -> user.edit(" ", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }

    // ==================== toggleStatus ====================

    @Test
    void toggleStatusShouldFlipEnabledAndDisabled() {
        AdminUserDo user = create();
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.DISABLED);
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    @Test
    void toggleStatusShouldProtectSuperAdmin() {
        AdminUserDo user = AdminUserDo.create("admin", "超级管理员", AdminRole.ADMIN, null, null, HASH);

        assertThat(user.isSuperAdmin()).isTrue();
        assertThatThrownBy(user::toggleStatus)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(UserErrorCode.ADMIN_SUPER_PROTECTED);
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    @Test
    void toggleStatusShouldAllowReEnableSuperAdmin() {
        AdminUserDo user = AdminUserDo.restore(1L, "admin", "超级管理员", AdminRole.ADMIN,
                "", "", HASH, AdminUserStatus.DISABLED, LocalDateTime.now(), null, null);

        // 已处于禁用态的超级管理员允许重新启用（不禁用即放行）
        user.toggleStatus();
        assertThat(user.getStatus()).isEqualTo(AdminUserStatus.ENABLED);
    }

    // ==================== changePassword ====================

    @Test
    void changePasswordShouldReplaceHash() {
        AdminUserDo user = create();
        String newHash = HASH + "-new";
        user.changePassword(newHash);
        assertThat(user.getPasswordHash()).isEqualTo(newHash);
    }

    @Test
    void changePasswordShouldFailWhenHashBlank() {
        AdminUserDo user = create();
        assertThatThrownBy(() -> user.changePassword(" "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.PARAM_ERROR);
    }
}
