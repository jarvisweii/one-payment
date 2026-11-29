package com.onepay.user.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 管理端用户领域服务实现：注入领域仓储接口，编排领域行为落库。
 * <p>本类是 domain 层唯一的 Spring 豁免点之一（@Service 注册、注入领域仓储接口）。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;

    @Override
    public AdminUserDo register(AdminUserDo adminUser) {
        if (adminUserRepository.existsByUsername(adminUser.getUsername())) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        adminUserRepository.save(adminUser);
        return adminUser;
    }

    @Override
    public AdminUserDo update(AdminUserDo adminUser) {
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    public AdminUserDo toggleStatus(AdminUserDo adminUser) {
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    public void resetPassword(AdminUserDo adminUser) {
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
}
