package com.onepay.user.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.page.Page;
import com.onepay.user.common.enums.AdminRole;
import com.onepay.user.common.enums.UserErrorCode;
import com.onepay.user.converter.AdminUserDtoConverter;
import com.onepay.user.converter.AdminUserEntityConverter;
import com.onepay.user.domain.AdminUser;
import com.onepay.user.dto.AdminUserCreateReqDTO;
import com.onepay.user.dto.AdminUserPageQueryReqDTO;
import com.onepay.user.dto.AdminUserResetPasswordReqDTO;
import com.onepay.user.dto.AdminUserRespDTO;
import com.onepay.user.dto.AdminUserUpdateReqDTO;
import com.onepay.user.persistence.entity.AdminUserEntity;
import com.onepay.user.persistence.repository.AdminUserPageQuery;
import com.onepay.user.persistence.repository.AdminUserRepository;
import com.onepay.user.service.AdminUserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户服务实现：编排（事务、查重、密码哈希、对象转换），不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link AdminUser} 的静态工厂与行为方法。
 * <p>密码哈希以私有方法收敛在本类内（spring-security-crypto 的 {@link BCryptPasswordEncoder}，
 * 不引入 Spring Security 全家桶）。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;
    private final AdminUserEntityConverter entityConverter;
    private final AdminUserDtoConverter dtoConverter;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Page<AdminUserRespDTO> page(AdminUserPageQueryReqDTO request) {
        var query = new AdminUserPageQuery(
                request.getUsername(),
                request.getName(),
                request.getRole(),
                request.getStatus());
        var result = adminUserRepository.page(request.getPage(), request.getSize(), query);
        List<AdminUserRespDTO> list = result.getRecords().stream()
                .map(dtoConverter::toDTO)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.getTotal(), list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserRespDTO create(AdminUserCreateReqDTO request) {
        if (adminUserRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(UserErrorCode.ADMIN_USERNAME_EXISTS);
        }
        AdminUser adminUser = AdminUser.create(request.getUsername(), request.getName(),
                AdminRole.fromCode(request.getRole()), request.getEmail(), request.getPhone(),
                hashPassword(request.getPassword()));
        AdminUserEntity entity = entityConverter.toEntity(adminUser);
        adminUserRepository.save(entity);
        return dtoConverter.toDTO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserRespDTO update(Long id, AdminUserUpdateReqDTO request) {
        AdminUserEntity entity = requireEntity(id);
        AdminUser adminUser = entityConverter.fromEntity(entity);
        adminUser.edit(request.getName(), request.getEmail(), request.getPhone());
        entityConverter.updateEntity(adminUser, entity);
        adminUserRepository.update(entity);
        return dtoConverter.toDTO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserRespDTO toggleStatus(Long id) {
        AdminUserEntity entity = requireEntity(id);
        AdminUser adminUser = entityConverter.fromEntity(entity);
        adminUser.toggleStatus();
        entityConverter.updateEntity(adminUser, entity);
        adminUserRepository.update(entity);
        return dtoConverter.toDTO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, AdminUserResetPasswordReqDTO request) {
        AdminUserEntity entity = requireEntity(id);
        AdminUser adminUser = entityConverter.fromEntity(entity);
        adminUser.changePassword(hashPassword(request.getNewPassword()));
        entityConverter.updateEntity(adminUser, entity);
        adminUserRepository.update(entity);
    }

    private AdminUserEntity requireEntity(Long id) {
        return adminUserRepository.findById(id)
                .orElseThrow(() -> new BusinessException(UserErrorCode.ADMIN_USER_NOT_FOUND));
    }

    /**
     * 密码哈希：BCrypt（spring-security-crypto，仅哈希用途，不引入 Spring Security 全家桶）。
     */
    private String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }
}
