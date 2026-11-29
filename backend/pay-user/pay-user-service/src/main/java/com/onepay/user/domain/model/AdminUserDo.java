package com.onepay.user.domain.model;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import java.time.LocalDateTime;

/**
 * 管理端用户聚合根（充血领域模型）：登录本管理后台的操作人员。
 * <p>纯 Java：手写必要 getter、无 setter；创建校验由静态工厂 {@link #create} 承载，
 * 状态迁移由行为方法承载。与普通用户（{@link CustomerUserDo}）完全独立，互不混用。</p>
 * <p>业务规则：用户名为 {@code admin} 的超级管理员不可禁用。</p>
 */
public class AdminUserDo {

    /**
     * 超级管理员用户名：不可禁用
     */
    public static final String SUPER_ADMIN_USERNAME = "admin";

    private Long id;
    private String username;
    private String name;
    private AdminRole role;
    private String email;
    private String phone;
    private String passwordHash;
    private AdminUserStatus status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private AdminUserDo() {
    }

    /**
     * 创建管理端用户：承载全部创建校验与默认值。
     * <p>密码哈希（BCrypt）由 app 编排层生成后传入，领域模型不持有明文密码。</p>
     */
    public static AdminUserDo create(String username, String name, AdminRole role,
                                   String email, String phone, String passwordHash) {
        if (username == null || username.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户名不能为空");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
        if (role == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "角色不能为空");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密码哈希不能为空");
        }
        AdminUserDo user = new AdminUserDo();
        user.username = username;
        user.name = name;
        user.role = role;
        user.email = email == null ? "" : email;
        user.phone = phone == null ? "" : phone;
        user.passwordHash = passwordHash;
        user.status = AdminUserStatus.ENABLED;
        return user;
    }

    /**
     * 编辑基础信息：name/email/phone。
     * <p>用户名与角色创建后不可变，不经此方法修改。</p>
     */
    public void edit(String name, String email, String phone) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
        this.name = name;
        this.email = email == null ? "" : email;
        this.phone = phone == null ? "" : phone;
    }

    /**
     * 启用/禁用切换（1↔0）。
     * <p>超级管理员（用户名 {@code admin}）不可禁用 → 7003。</p>
     */
    public void toggleStatus() {
        if (isSuperAdmin() && status == AdminUserStatus.ENABLED) {
            throw new BusinessException(UserErrorCode.ADMIN_SUPER_PROTECTED);
        }
        this.status = status == AdminUserStatus.ENABLED ? AdminUserStatus.DISABLED : AdminUserStatus.ENABLED;
    }

    /**
     * 重置密码：密码哈希由 app 编排层生成后传入。
     */
    public void changePassword(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密码哈希不能为空");
        }
        this.passwordHash = newPasswordHash;
    }

    /**
     * 是否超级管理员
     */
    public boolean isSuperAdmin() {
        return SUPER_ADMIN_USERNAME.equals(username);
    }

    /**
     * 重构工厂：仅供持久化层重建领域对象，绕过创建校验。
     * <p>所有字段（含 null）原样赋值；枚举由调用方经 {@code fromCode} 还原后传入。
     * createdAt/updatedAt 为读侧展示字段（响应视图需要），写侧由持久层维护。</p>
     */
    public static AdminUserDo restore(Long id, String username, String name, AdminRole role,
                                    String email, String phone, String passwordHash,
                                    AdminUserStatus status, LocalDateTime lastLoginAt,
                                    LocalDateTime createdAt, LocalDateTime updatedAt) {
        AdminUserDo user = new AdminUserDo();
        user.id = id;
        user.username = username;
        user.name = name;
        user.role = role;
        user.email = email;
        user.phone = phone;
        user.passwordHash = passwordHash;
        user.status = status;
        user.lastLoginAt = lastLoginAt;
        user.createdAt = createdAt;
        user.updatedAt = updatedAt;
        return user;
    }

    /**
     * 仅供仓储实现回填持久化主键（insert 后 MyBatis-Plus 回填），业务代码不得调用。
     */
    public void assignId(Long id) {
        this.id = id;
    }

    // ==================== getter（无 setter） ====================

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public AdminRole getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public AdminUserStatus getStatus() {
        return status;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
