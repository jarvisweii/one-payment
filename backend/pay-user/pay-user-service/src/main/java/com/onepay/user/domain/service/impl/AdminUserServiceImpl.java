package com.onepay.user.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 管理端用户领域服务实现：承载业务规则（字段校验、默认值、超级管理员保护、状态迁移）与读写编排。
 * <p>本类是 domain 层唯一的 Spring 豁免点之一（@Service 注册、注入领域仓储接口）；
 * 密码哈希由 app 层完成后写入领域对象。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;

    @Override
    public AdminUserDo register(AdminUserDo adminUser) {
        if (adminUser.getUsername() == null || adminUser.getUsername().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户名不能为空");
        }
        validateName(adminUser.getName());
        if (adminUser.getRole() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "角色不能为空");
        }
        if (adminUser.getPasswordHash() == null || adminUser.getPasswordHash().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密码哈希不能为空");
        }
        if (adminUserRepository.existsByUsername(adminUser.getUsername())) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        adminUser.setEmail(adminUser.getEmail() == null ? "" : adminUser.getEmail());
        adminUser.setPhone(adminUser.getPhone() == null ? "" : adminUser.getPhone());
        adminUser.setStatus(AdminUserStatus.ENABLED);
        adminUserRepository.save(adminUser);
        return adminUser;
    }

    @Override
    public AdminUserDo update(AdminUserDo input) {
        AdminUserDo adminUser = requireByUsername(input.getUsername());
        validateName(input.getName());
        adminUser.setName(input.getName());
        adminUser.setEmail(input.getEmail() == null ? "" : input.getEmail());
        adminUser.setPhone(input.getPhone() == null ? "" : input.getPhone());
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    public AdminUserDo toggleStatus(AdminUserDo input) {
        AdminUserDo adminUser = requireByUsername(input.getUsername());
        if (AdminUserDo.SUPER_ADMIN_USERNAME.equals(adminUser.getUsername())
                && adminUser.getStatus() == AdminUserStatus.ENABLED) {
            throw new BusinessException(UserErrorCode.ADMIN_SUPER_PROTECTED);
        }
        adminUser.setStatus(adminUser.getStatus() == AdminUserStatus.ENABLED
                ? AdminUserStatus.DISABLED : AdminUserStatus.ENABLED);
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    public void resetPassword(AdminUserDo input) {
        AdminUserDo adminUser = requireByUsername(input.getUsername());
        if (input.getPasswordHash() == null || input.getPasswordHash().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密码哈希不能为空");
        }
        adminUser.setPasswordHash(input.getPasswordHash());
        adminUserRepository.update(adminUser);
    }

    @Override
    public AdminUserDo requireByUsername(String username) {
        return adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));
    }

    @Override
    public PageResult<AdminUserDo> page(int page, int size, AdminUserPageQuery query) {
        return adminUserRepository.page(page, size, query);
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
    }
}
