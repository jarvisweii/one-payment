package com.onepay.user.persistence.repository.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.persistence.entity.AdminUserEntity;
import com.onepay.user.persistence.mapper.AdminUserMapper;
import com.onepay.user.persistence.repository.AdminUserPageQuery;
import com.onepay.user.persistence.repository.AdminUserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 管理端用户仓储实现：所有 LambdaQueryWrapper / 分页构造均收敛在此，
 * 向上屏蔽 Mapper 细节；读写均为 t_admin_user 单表操作。
 * 唯一键冲突以 {@link org.springframework.dao.DuplicateKeyException} 原样抛出，由调用方决定重试或报错语义。
 */
@Repository
@RequiredArgsConstructor
public class AdminUserRepositoryImpl implements AdminUserRepository {

    private final AdminUserMapper adminUserMapper;

    @Override
    public void save(AdminUserEntity entity) {
        adminUserMapper.insert(entity);
    }

    @Override
    public void update(AdminUserEntity entity) {
        adminUserMapper.updateById(entity);
    }

    @Override
    public Optional<AdminUserEntity> findById(Long id) {
        return Optional.ofNullable(adminUserMapper.selectById(id));
    }

    @Override
    public boolean existsByUsername(String username) {
        return adminUserMapper.selectCount(new LambdaQueryWrapper<AdminUserEntity>()
                .eq(AdminUserEntity::getUsername, username)) > 0;
    }

    @Override
    public Page<AdminUserEntity> page(long page, long size, AdminUserPageQuery query) {
        LambdaQueryWrapper<AdminUserEntity> wrapper = new LambdaQueryWrapper<AdminUserEntity>()
                .like(query.username() != null && !query.username().isBlank(),
                        AdminUserEntity::getUsername, query.username())
                .like(query.name() != null && !query.name().isBlank(),
                        AdminUserEntity::getName, query.name())
                .eq(query.role() != null, AdminUserEntity::getRole, query.role())
                .eq(query.status() != null, AdminUserEntity::getStatus, query.status())
                .orderByDesc(AdminUserEntity::getCreatedAt);
        return adminUserMapper.selectPage(new Page<>(page, size), wrapper);
    }
}
