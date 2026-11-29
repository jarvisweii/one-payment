package com.onepay.user.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 管理端用户领域服务：承载业务实现（唯一键查重、定位、仓储编排），
 * app 层经本服务操作管理端用户聚合，不直接依赖仓储。
 * <p>本类是 domain 层唯一的 Spring 豁免点之一（@Service 注册、注入领域仓储接口）；
 * 其余 domain 代码保持纯 Java。密码哈希由 app 层完成后传入，本服务不持有明文密码。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;

    /**
     * 新增管理端用户：用户名查重（7001）→ 领域工厂校验 → 落库。
     */
    public AdminUserDo create(String username, String name, AdminRole role,
                              String email, String phone, String passwordHash) {
        if (adminUserRepository.existsByUsername(username)) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        AdminUserDo adminUser = AdminUserDo.create(username, name, role, email, phone, passwordHash);
        adminUserRepository.save(adminUser);
        return adminUser;
    }

    /**
     * 编辑管理端用户：定位 → 领域行为校验 → 同步落库。
     */
    public AdminUserDo update(String username, String name, String email, String phone) {
        AdminUserDo adminUser = requireByUsername(username);
        adminUser.edit(name, email, phone);
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    /**
     * 启用 / 禁用切换（超级管理员不可禁用 → 7003）。
     */
    public AdminUserDo toggleStatus(String username) {
        AdminUserDo adminUser = requireByUsername(username);
        adminUser.toggleStatus();
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    /**
     * 重置密码：定位 → 领域行为修改密码哈希 → 落库。
     */
    public void resetPassword(String username, String passwordHash) {
        AdminUserDo adminUser = requireByUsername(username);
        adminUser.changePassword(passwordHash);
        adminUserRepository.update(adminUser);
    }

    /**
     * 按用户名加载管理端用户（不存在抛 7002）。
     */
    public AdminUserDo requireByUsername(String username) {
        return adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));
    }

    /**
     * 分页查询管理端用户（过滤 / 排序细节由仓储承载）。
     */
    public PageResult<AdminUserDo> page(int page, int size, AdminUserPageQuery query) {
        return adminUserRepository.page(page, size, query);
    }
}
