package com.onepay.user.service;

import com.onepay.common.page.Page;
import com.onepay.user.dto.AdminUserCreateReqDTO;
import com.onepay.user.dto.AdminUserPageQueryReqDTO;
import com.onepay.user.dto.AdminUserResetPasswordReqDTO;
import com.onepay.user.dto.AdminUserRespDTO;
import com.onepay.user.dto.AdminUserUpdateReqDTO;

/**
 * 管理端用户服务：登录本管理后台的操作人员全生命周期
 * （新增/编辑/启停/重置密码/查询）。与普通用户服务完全独立。
 */
public interface AdminUserService {

    /**
     * 分页查询管理端用户：t_admin_user 单表过滤（username/name 模糊、role/status 精确），
     * 按 created_at 倒序；不含密码哈希。
     */
    Page<AdminUserRespDTO> page(AdminUserPageQueryReqDTO request);

    /**
     * 新增管理端用户：status=1 启用；初始密码 BCrypt 哈希后存储；
     * 用户名重复 → 7001。
     */
    AdminUserRespDTO create(AdminUserCreateReqDTO request);

    /**
     * 编辑管理端用户基础信息（name/email/phone）；username/role 创建后不可变，status 不可经此修改。
     */
    AdminUserRespDTO update(Long id, AdminUserUpdateReqDTO request);

    /**
     * 启用/禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用 → 7003。
     */
    AdminUserRespDTO toggleStatus(Long id);

    /**
     * 重置密码：新密码 BCrypt 哈希后存储。
     */
    void resetPassword(Long id, AdminUserResetPasswordReqDTO request);
}
