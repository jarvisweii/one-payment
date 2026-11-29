package com.onepay.user.app.impl;

import com.onepay.user.app.AdminUserAppService;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.domain.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户应用服务实现（app 层编排）：事务边界、密码哈希（BCrypt，原始密码不外传），
 * 业务实现委托领域服务 {@link AdminUserService}；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class AdminUserAppServiceImpl implements AdminUserAppService {

    private final AdminUserService adminUserService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<AdminUserDo> page(AdminUserPageQuery query) {
        return adminUserService.page(query.page(), query.size(),
                new com.onepay.user.domain.repository.AdminUserPageQuery(
                        query.username(), query.name(), query.role(), query.status()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo create(AdminUserCreateCmd cmd) {
        return adminUserService.create(cmd.username(), cmd.name(),
                AdminRole.fromCode(cmd.role()), cmd.email(), cmd.phone(),
                hashPassword(cmd.password()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo update(AdminUserUpdateCmd cmd) {
        return adminUserService.update(cmd.username(), cmd.name(), cmd.email(), cmd.phone());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo toggleStatus(String username) {
        return adminUserService.toggleStatus(username);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(AdminUserResetPasswordCmd cmd) {
        adminUserService.resetPassword(cmd.username(), hashPassword(cmd.newPassword()));
    }

    /**
     * 密码哈希：BCrypt（spring-security-crypto，仅哈希用途，不引入 Spring Security 全家桶）。
     */
    private String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }
}
