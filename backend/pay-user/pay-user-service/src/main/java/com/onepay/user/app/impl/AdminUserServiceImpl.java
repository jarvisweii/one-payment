package com.onepay.user.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.Page;
import com.onepay.user.adapter.dto.AdminUserCreateReqDto;
import com.onepay.user.adapter.dto.AdminUserPageQueryDto;
import com.onepay.user.adapter.dto.AdminUserResetPasswordDto;
import com.onepay.user.adapter.dto.AdminUserUpdateReqDto;
import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.app.AdminUserService;
import com.onepay.user.app.converter.AdminUserVoConverter;
import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.UserErrorCode;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户服务实现（app 层编排）：事务、查重、密码哈希、出参组装，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link AdminUserDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达。
 * <p>密码哈希经 {@link PasswordEncoder}（spring-security-crypto，仅哈希用途，
 * 不引入 Spring Security 全家桶）。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;
    private final AdminUserVoConverter dtoConverter;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Page<AdminUserVo> page(AdminUserPageQueryDto request) {
        var query = new AdminUserPageQuery(
                request.getUsername(),
                request.getName(),
                request.getRole(),
                request.getStatus());
        var result = adminUserRepository.page(request.getPage(), request.getSize(), query);
        List<AdminUserVo> list = result.records().stream()
                .map(dtoConverter::toVo)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.total(), list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVo create(AdminUserCreateReqDto request) {
        if (adminUserRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        AdminUserDo adminUser = AdminUserDo.create(request.getUsername(), request.getName(),
                AdminRole.fromCode(request.getRole()), request.getEmail(), request.getPhone(),
                hashPassword(request.getPassword()));
        adminUserRepository.save(adminUser);
        return dtoConverter.toVo(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVo update(String username, AdminUserUpdateReqDto request) {
        AdminUserDo adminUser = requireUser(username);
        adminUser.edit(request.getName(), request.getEmail(), request.getPhone());
        adminUserRepository.update(adminUser);
        return dtoConverter.toVo(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVo toggleStatus(String username) {
        AdminUserDo adminUser = requireUser(username);
        adminUser.toggleStatus();
        adminUserRepository.update(adminUser);
        return dtoConverter.toVo(adminUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(String username, AdminUserResetPasswordDto request) {
        AdminUserDo adminUser = requireUser(username);
        adminUser.changePassword(hashPassword(request.getNewPassword()));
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
