package com.onepay.user.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.AdminUserRepository;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.infrastructure.converter.AdminUserPoConverter;
import com.onepay.user.infrastructure.persistence.entity.AdminUserPo;
import com.onepay.user.infrastructure.persistence.mapper.AdminUserMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 管理端用户仓储实现（infrastructure 层）：所有 LambdaQueryWrapper / 分页构造收敛在此，
 * entity ↔ 领域模型转换经 {@link AdminUserPoConverter} 完成，向上只暴露领域模型。
 * <p>读写均为 t_admin_user 单表操作；唯一键冲突以 DuplicateKeyException 原样抛出，
 * 由调用方决定重试或报错语义。</p>
 */
@Repository
@RequiredArgsConstructor
public class AdminUserRepositoryImpl implements AdminUserRepository {

    private final AdminUserMapper adminUserMapper;
    private final AdminUserPoConverter entityConverter;

    @Override
    public void save(AdminUserDo user) {
        AdminUserPo entity = entityConverter.toEntity(user);
        adminUserMapper.insert(entity);
        user.assignId(entity.getId());
    }

    @Override
    public void update(AdminUserDo user) {
        AdminUserPo entity = adminUserMapper.selectById(user.getId());
        if (entity == null) {
            throw new IllegalStateException("管理端用户不存在: id=" + user.getId());
        }
        entityConverter.updateEntity(user, entity);
        adminUserMapper.updateById(entity);
    }

    @Override
    public boolean existsByUsername(String username) {
        return adminUserMapper.selectCount(new LambdaQueryWrapper<AdminUserPo>()
                .eq(AdminUserPo::getUsername, username)) > 0;
    }

    @Override
    public Optional<AdminUserDo> findByUsername(String username) {
        return Optional.ofNullable(adminUserMapper.selectOne(
                        new LambdaQueryWrapper<AdminUserPo>()
                                .eq(AdminUserPo::getUsername, username)))
                .map(entityConverter::fromEntity);
    }

    @Override
    public PageResult<AdminUserDo> page(long page, long size, AdminUserPageQuery query) {
        LambdaQueryWrapper<AdminUserPo> wrapper = new LambdaQueryWrapper<AdminUserPo>()
                .like(query.username() != null && !query.username().isBlank(),
                        AdminUserPo::getUsername, query.username())
                .like(query.name() != null && !query.name().isBlank(),
                        AdminUserPo::getName, query.name())
                .eq(query.role() != null, AdminUserPo::getRole, query.role())
                .eq(query.status() != null, AdminUserPo::getStatus, query.status())
                .orderByDesc(AdminUserPo::getCreatedAt);
        Page<AdminUserPo> result = adminUserMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(entityConverter::fromEntity).toList());
    }
}
