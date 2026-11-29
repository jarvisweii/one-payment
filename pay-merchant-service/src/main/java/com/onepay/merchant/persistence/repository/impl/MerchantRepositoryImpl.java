package com.onepay.merchant.persistence.repository.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.merchant.persistence.entity.MerchantEntity;
import com.onepay.merchant.persistence.entity.MerchantKeyPairEntity;
import com.onepay.merchant.persistence.mapper.MerchantKeyPairMapper;
import com.onepay.merchant.persistence.mapper.MerchantMapper;
import com.onepay.merchant.persistence.repository.MerchantPageQuery;
import com.onepay.merchant.persistence.repository.MerchantRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 商户仓储实现：所有 LambdaQueryWrapper / 分页构造均收敛在此，
 * 向上屏蔽 Mapper 细节；读写均为 t_merchant / t_merchant_key_pair 单表操作。
 * 唯一键冲突以 {@link org.springframework.dao.DuplicateKeyException} 原样抛出，由调用方决定重试或报错语义。
 */
@Repository
@RequiredArgsConstructor
public class MerchantRepositoryImpl implements MerchantRepository {

    private final MerchantMapper merchantMapper;
    private final MerchantKeyPairMapper merchantKeyPairMapper;

    @Override
    public void save(MerchantEntity entity) {
        merchantMapper.insert(entity);
    }

    @Override
    public void update(MerchantEntity entity) {
        merchantMapper.updateById(entity);
    }

    @Override
    public Optional<MerchantEntity> findById(Long id) {
        return Optional.ofNullable(merchantMapper.selectById(id));
    }

    @Override
    public Optional<MerchantEntity> findByMerchantNo(Integer merchantNo) {
        return Optional.ofNullable(merchantMapper.selectOne(
                new LambdaQueryWrapper<MerchantEntity>()
                        .eq(MerchantEntity::getMerchantNo, merchantNo)));
    }

    @Override
    public boolean existsByAppId(String appId) {
        return merchantMapper.selectCount(new LambdaQueryWrapper<MerchantEntity>()
                .eq(MerchantEntity::getAppId, appId)) > 0;
    }

    @Override
    public Page<MerchantEntity> page(long page, long size, MerchantPageQuery query) {
        LambdaQueryWrapper<MerchantEntity> wrapper = new LambdaQueryWrapper<MerchantEntity>()
                .like(query.name() != null && !query.name().isBlank(),
                        MerchantEntity::getName, query.name())
                .eq(query.status() != null, MerchantEntity::getStatus, query.status())
                .ge(query.createdAtFrom() != null, MerchantEntity::getCreatedAt, query.createdAtFrom())
                .le(query.createdAtTo() != null, MerchantEntity::getCreatedAt, query.createdAtTo())
                .orderByDesc(MerchantEntity::getCreatedAt);
        return merchantMapper.selectPage(new Page<>(page, size), wrapper);
    }

    @Override
    public void saveKeyPair(MerchantKeyPairEntity entity) {
        merchantKeyPairMapper.insert(entity);
    }

    @Override
    public List<MerchantKeyPairEntity> findKeyPairsByMerchantNo(Integer merchantNo) {
        return merchantKeyPairMapper.selectList(new LambdaQueryWrapper<MerchantKeyPairEntity>()
                .eq(MerchantKeyPairEntity::getMerchantNo, merchantNo)
                .orderByAsc(MerchantKeyPairEntity::getType));
    }

    @Override
    public Optional<MerchantKeyPairEntity> findKeyPair(Integer merchantNo, int type) {
        return Optional.ofNullable(merchantKeyPairMapper.selectOne(
                new LambdaQueryWrapper<MerchantKeyPairEntity>()
                        .eq(MerchantKeyPairEntity::getMerchantNo, merchantNo)
                        .eq(MerchantKeyPairEntity::getType, type)));
    }
}
