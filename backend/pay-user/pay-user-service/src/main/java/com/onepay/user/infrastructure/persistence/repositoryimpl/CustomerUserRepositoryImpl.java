package com.onepay.user.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.CustomerUserRepository;
import com.onepay.user.domain.repository.PageResult;
import com.onepay.user.infrastructure.converter.CustomerUserPoConverter;
import com.onepay.user.infrastructure.persistence.entity.CustomerUserPo;
import com.onepay.user.infrastructure.persistence.mapper.UserMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 普通用户仓储实现（infrastructure 层）：所有 LambdaQueryWrapper / 分页构造收敛在此，
 * entity ↔ 领域模型转换经 {@link CustomerUserPoConverter} 完成，向上只暴露领域模型。
 * <p>读写均为 t_user 单表操作；唯一键冲突以 DuplicateKeyException 原样抛出，
 * 由调用方决定重试或报错语义。</p>
 */
@Repository
@RequiredArgsConstructor
public class CustomerUserRepositoryImpl implements CustomerUserRepository {

    private final UserMapper userMapper;
    private final CustomerUserPoConverter entityConverter;

    @Override
    public void save(CustomerUserDo user) {
        CustomerUserPo entity = entityConverter.toEntity(user);
        userMapper.insert(entity);
        user.assignId(entity.getId());
    }

    @Override
    public void update(CustomerUserDo user) {
        CustomerUserPo entity = userMapper.selectById(user.getId());
        if (entity == null) {
            throw new IllegalStateException("普通用户不存在: id=" + user.getId());
        }
        entityConverter.updateEntity(user, entity);
        userMapper.updateById(entity);
    }

    @Override
    public Optional<CustomerUserDo> findById(Long id) {
        return Optional.ofNullable(userMapper.selectById(id)).map(entityConverter::fromEntity);
    }

    @Override
    public Optional<CustomerUserDo> findByUserNo(Integer userNo) {
        return Optional.ofNullable(userMapper.selectOne(
                        new LambdaQueryWrapper<CustomerUserPo>()
                                .eq(CustomerUserPo::getUserNo, userNo)))
                .map(entityConverter::fromEntity);
    }

    @Override
    public PageResult<CustomerUserDo> page(long page, long size, CustomerUserPageQuery query) {
        LambdaQueryWrapper<CustomerUserPo> wrapper = new LambdaQueryWrapper<CustomerUserPo>()
                .like(query.username() != null && !query.username().isBlank(),
                        CustomerUserPo::getUsername, query.username())
                .like(query.name() != null && !query.name().isBlank(),
                        CustomerUserPo::getName, query.name())
                .eq(query.status() != null, CustomerUserPo::getStatus, query.status())
                .eq(query.merchantNo() != null, CustomerUserPo::getMerchantNo, query.merchantNo())
                .orderByDesc(CustomerUserPo::getCreatedAt);
        Page<CustomerUserPo> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(entityConverter::fromEntity).toList());
    }
}
