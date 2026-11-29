package com.onepay.user.app;

import com.onepay.common.page.Page;
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;

/**
 * 管理端用户服务：登录本管理后台的操作人员全生命周期
 * （新增/编辑/启停/重置密码/查询）。与普通用户服务完全独立。
 */
public interface AdminUserService {

    /**
     * 分页查询管理端用户：t_admin_user 单表过滤（username/name 模糊、role/status 精确），
     * 按 created_at 倒序；不含密码哈希。
     */
    Page<AdminUserVo> page(AdminUserPageQueryDto request);

    /**
     * 新增管理端用户：status=1 启用；初始密码 BCrypt 哈希后存储；
     * 用户名重复 → 7001。
     */
    AdminUserVo create(AdminUserCreateReqDto request);

    /**
     * 编辑管理端用户基础信息（name/email/phone）；username/role 创建后不可变，status 不可经此修改。
     */
    AdminUserVo update(String username, AdminUserUpdateReqDto request);

    /**
     * 启用/禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用 → 7003。
     */
    AdminUserVo toggleStatus(String username);

    /**
     * 重置密码：新密码 BCrypt 哈希后存储。
     */
    void resetPassword(String username, AdminUserResetPasswordDto request);
}
