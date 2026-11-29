package com.onepay.user.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.user.app.AdminUserAppService;
import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户应用服务实现（app 层编排）：事务、查重、密码哈希，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link AdminUserDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 * <p>密码哈希经 {@link PasswordEncoder}（spring-security-crypto，仅哈希用途，
 * 不引入 Spring Security 全家桶）。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserAppServiceImpl implements AdminUserAppService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<AdminUserDo> page(AdminUserPageQuery query) {
        return adminUserRepository.page(query.page(), query.size(),
                new com.onepay.user.domain.repository.AdminUserPageQuery(query.username(), query.name(), query.role(), query.status()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo create(AdminUserCreateCmd cmd) {
        if (adminUserRepository.existsByUsername(cmd.username())) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        AdminUserDo adminUser = AdminUserDo.create(cmd.username(), cmd.name(),
                AdminRole.fromCode(cmd.role()), cmd.email(), cmd.phone(),
                hashPassword(cmd.password()));
        adminUserRepository.save(adminUser);
        return adminUser;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo update(AdminUserUpdateCmd cmd) {
        AdminUserDo adminUser = requireUser(cmd.username());
        adminUser.edit(cmd.name(), cmd.email(), cmd.phone());
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserDo toggleStatus(String username) {
        AdminUserDo adminUser = requireUser(username);
        adminUser.toggleStatus();
        adminUserRepository.update(adminUser);
        return adminUser;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(AdminUserResetPasswordCmd cmd) {
        AdminUserDo adminUser = requireUser(cmd.username());
        adminUser.changePassword(hashPassword(cmd.newPassword()));
        adminUserRepository.update(adminUser);
    }

    private AdminUserDo requireUser(String username) {
        return adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));
    }

    /**
     * 密码哈希：BCrypt（spring-security-crypto，仅哈希用途，不引入 Spring Security 全家桶）。
     */
    private String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }
}
