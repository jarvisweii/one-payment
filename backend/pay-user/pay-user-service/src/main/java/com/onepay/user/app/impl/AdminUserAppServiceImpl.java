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
 * 管理端用户应用服务实现（app 层编排）：事务边界、Cmd → 领域对象组装、密码哈希、
 * 领域行为调度（edit / toggleStatus / changePassword）与落库委托；
 * 领域服务入参一律为 AdminUserDo。出参为领域对象 Do，前端视图由 adapter 层转换组装。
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
        // Cmd → Do：领域工厂承载创建校验与默认值；密码哈希在编排层完成
        AdminUserDo adminUser = AdminUserDo.create(cmd.username(), cmd.name(),
                AdminRole.fromCode(cmd.role()), cmd.email(), cmd.phone(),
                hashPassword(cmd.password()));
        return adminUserService.register(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo update(AdminUserUpdateCmd cmd) {
        AdminUserDo adminUser = adminUserService.requireByUsername(cmd.username());
        adminUser.edit(cmd.name(), cmd.email(), cmd.phone());
        return adminUserService.update(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo toggleStatus(String username) {
        AdminUserDo adminUser = adminUserService.requireByUsername(username);
        adminUser.toggleStatus();
        return adminUserService.toggleStatus(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(AdminUserResetPasswordCmd cmd) {
        AdminUserDo adminUser = adminUserService.requireByUsername(cmd.username());
        adminUser.changePassword(hashPassword(cmd.newPassword()));
        adminUserService.resetPassword(adminUser);
    }

    /**
     * 密码哈希：BCrypt（spring-security-crypto，仅哈希用途，不引入 Spring Security 全家桶）。
     */
    private String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }
}
