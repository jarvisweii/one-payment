package com.onepay.user.domain.service;

import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.PageResult;

/**
 * 管理端用户领域服务契约：承载业务实现（唯一键查重、定位、仓储编排），
 * app 层经本服务操作管理端用户聚合，不直接依赖仓储。
 * <p>密码哈希由 app 层完成后传入，本契约不涉及明文密码。</p>
 */
public interface AdminUserService {

    /**
     * 新增管理端用户：用户名查重（7001）→ 领域工厂校验 → 落库。
     */
    AdminUserDo create(String username, String name, AdminRole role,
                       String email, String phone, String passwordHash);

    /**
     * 编辑管理端用户：定位 → 领域行为校验 → 同步落库。
     */
    AdminUserDo update(String username, String name, String email, String phone);

    /**
     * 启用 / 禁用切换（超级管理员不可禁用 → 7003）。
     */
    AdminUserDo toggleStatus(String username);

    /**
     * 重置密码：定位 → 领域行为修改密码哈希 → 落库。
     */
    void resetPassword(String username, String passwordHash);

    /**
     * 按用户名加载管理端用户（不存在抛 7002）。
     */
    AdminUserDo requireByUsername(String username);

    /**
     * 分页查询管理端用户（过滤 / 排序细节由仓储承载）。
     */
    PageResult<AdminUserDo> page(int page, int size, AdminUserPageQuery query);
}
