package com.onepay.user.persistence.repository.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.persistence.entity.UserEntity;
import com.onepay.user.persistence.mapper.UserMapper;
import com.onepay.user.persistence.repository.CustomerUserPageQuery;
import com.onepay.user.persistence.repository.CustomerUserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 普通用户仓储实现：所有 LambdaQueryWrapper / 分页构造均收敛在此，
 * 向上屏蔽 Mapper 细节；读写均为 t_user 单表操作。
 * 唯一键冲突以 {@link org.springframework.dao.DuplicateKeyException} 原样抛出，由调用方决定重试或报错语义。
 */
@Repository
@RequiredArgsConstructor
public class CustomerUserRepositoryImpl implements CustomerUserRepository {

    private final UserMapper userMapper;

    @Override
    public void save(UserEntity entity) {
        userMapper.insert(entity);
    }

    @Override
    public void update(UserEntity entity) {
        userMapper.updateById(entity);
    }

    @Override
    public Optional<UserEntity> findById(Long id) {
        return Optional.ofNullable(userMapper.selectById(id));
    }

    @Override
    public Optional<UserEntity> findByUserNo(Integer userNo) {
        return Optional.ofNullable(userMapper.selectOne(
                new LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getUserNo, userNo)));
    }

    @Override
    public Page<UserEntity> page(long page, long size, CustomerUserPageQuery query) {
        LambdaQueryWrapper<UserEntity> wrapper = new LambdaQueryWrapper<UserEntity>()
                .like(query.username() != null && !query.username().isBlank(),
                        UserEntity::getUsername, query.username())
                .like(query.name() != null && !query.name().isBlank(),
                        UserEntity::getName, query.name())
                .eq(query.status() != null, UserEntity::getStatus, query.status())
                .eq(query.merchantNo() != null, UserEntity::getMerchantNo, query.merchantNo())
                .orderByDesc(UserEntity::getCreatedAt);
        return userMapper.selectPage(new Page<>(page, size), wrapper);
    }
}
