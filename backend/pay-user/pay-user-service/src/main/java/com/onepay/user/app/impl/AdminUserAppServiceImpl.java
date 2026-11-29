package com.onepay.user.app.impl;

import com.onepay.common.page.PageResult;
import com.onepay.user.app.AdminUserAppService;
import com.onepay.user.app.converter.AdminUserCmdConverter;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户应用服务实现（app 层编排）：事务边界、Cmd → Do 转换（converter）、
 * 密码哈希与领域服务委托。业务规则全部在领域服务中。
 */
@Service
@RequiredArgsConstructor
public class AdminUserAppServiceImpl implements AdminUserAppService {

    private final AdminUserService adminUserService;
    private final AdminUserCmdConverter cmdConverter;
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
        AdminUserDo adminUser = cmdConverter.toDo(cmd);
        adminUser.setPasswordHash(hashPassword(cmd.password()));
        return adminUserService.register(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo update(AdminUserUpdateCmd cmd) {
        return adminUserService.update(cmdConverter.toDo(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo toggleStatus(String username) {
        AdminUserDo target = new AdminUserDo();
        target.setUsername(username);
        return adminUserService.toggleStatus(target);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(AdminUserResetPasswordCmd cmd) {
        AdminUserDo target = cmdConverter.toDo(cmd);
        target.setPasswordHash(hashPassword(cmd.newPassword()));
        adminUserService.resetPassword(target);
    }

    /**
     * 密码哈希：BCrypt（spring-security-crypto，仅哈希用途，不引入 Spring Security 全家桶）。
     */
    private String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }
}
