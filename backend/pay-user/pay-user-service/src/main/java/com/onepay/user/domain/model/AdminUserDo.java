package com.onepay.user.domain.model;

import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 管理端用户领域对象（数据载体）：登录本管理后台的操作人员。
 * <p>业务规则（字段校验、默认值、超级管理员保护、状态迁移）由领域服务
 * {@code AdminUserService} 承载，本类不再包含行为方法；层间转换统一由 MapStruct converter 完成。</p>
 * <p>与普通用户（{@link CustomerUserDo}）完全独立，互不混用。</p>
 */
@Data
public class AdminUserDo {

    /**
     * 超级管理员用户名：不可禁用
     */
    public static final String SUPER_ADMIN_USERNAME = "admin";

    /**
     * 主键（持久化层回填，不对外暴露）
     */
    private Long id;

    /**
     * 用户名，全局唯一
     */
    private String username;

    /**
     * 姓名
     */
    private String name;

    /**
     * 角色
     */
    private AdminRole role;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 密码哈希（BCrypt，由 app 编排层生成后写入）
     */
    private String passwordHash;

    /**
     * 状态
     */
    private AdminUserStatus status;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginAt;

    /**
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime updatedAt;
}
