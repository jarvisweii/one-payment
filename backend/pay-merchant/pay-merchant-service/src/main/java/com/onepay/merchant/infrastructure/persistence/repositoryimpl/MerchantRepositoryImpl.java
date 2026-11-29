package com.onepay.merchant.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
import com.onepay.merchant.domain.repository.PageResult;
import com.onepay.merchant.infrastructure.converter.MerchantPoConverter;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantKeyPairPo;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantPo;
import com.onepay.merchant.infrastructure.persistence.mapper.MerchantKeyPairMapper;
import com.onepay.merchant.infrastructure.persistence.mapper.MerchantMapper;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 商户仓储实现（infrastructure 层）：所有 LambdaQueryWrapper / 分页构造收敛在此，
 * entity ↔ 领域模型转换经 {@link MerchantPoConverter} 完成，向上只暴露领域模型。
 * <p>读写均为 t_merchant / t_merchant_key_pair 单表操作；唯一键冲突以
 * DuplicateKeyException 原样抛出，由调用方决定重试或报错语义。</p>
 */
@Repository
@RequiredArgsConstructor
public class MerchantRepositoryImpl implements MerchantRepository {

    private final MerchantMapper merchantMapper;
    private final MerchantKeyPairMapper merchantKeyPairMapper;
    private final MerchantPoConverter entityConverter;

    @Override
    public void save(MerchantDo merchant) {
        MerchantPo entity = entityConverter.toEntity(merchant);
        merchantMapper.insert(entity);
        merchant.assignId(entity.getId());
    }

    @Override
    public void update(MerchantDo merchant) {
        MerchantPo entity = merchantMapper.selectById(merchant.getId());
        if (entity == null) {
            throw new IllegalStateException("商户不存在: id=" + merchant.getId());
        }
        entityConverter.updateEntity(merchant, entity);
        merchantMapper.updateById(entity);
    }

    @Override
    public Optional<MerchantDo> findById(Long id) {
        return Optional.ofNullable(merchantMapper.selectById(id)).map(entityConverter::fromEntity);
    }

    @Override
    public Optional<MerchantDo> findByMerchantNo(Integer merchantNo) {
        return Optional.ofNullable(merchantMapper.selectOne(
                        new LambdaQueryWrapper<MerchantPo>()
                                .eq(MerchantPo::getMerchantNo, merchantNo)))
                .map(entityConverter::fromEntity);
    }

    @Override
    public boolean existsByAppId(String appId) {
        return merchantMapper.selectCount(new LambdaQueryWrapper<MerchantPo>()
                .eq(MerchantPo::getAppId, appId)) > 0;
    }

    @Override
    public PageResult<MerchantDo> page(long page, long size, MerchantPageQuery query) {
        LambdaQueryWrapper<MerchantPo> wrapper = new LambdaQueryWrapper<MerchantPo>()
                .like(query.name() != null && !query.name().isBlank(),
                        MerchantPo::getName, query.name())
                .eq(query.status() != null, MerchantPo::getStatus, query.status())
                .ge(query.createdAtFrom() != null, MerchantPo::getCreatedAt, query.createdAtFrom())
                .le(query.createdAtTo() != null, MerchantPo::getCreatedAt, query.createdAtTo())
                .orderByDesc(MerchantPo::getCreatedAt);
        Page<MerchantPo> result = merchantMapper.selectPage(new Page<>(page, size), wrapper);
        List<MerchantDo> merchants = result.getRecords().stream().map(entityConverter::fromEntity).toList();
        return PageResult.of(result.getTotal(), merchants);
    }

    @Override
    public void saveKeyPair(MerchantKeyPairDo keyPair) {
        merchantKeyPairMapper.insert(entityConverter.toKeyPairEntity(keyPair));
    }

    @Override
    public List<MerchantKeyPairDo> findKeyPairsByMerchantNo(Integer merchantNo) {
        return merchantKeyPairMapper.selectList(new LambdaQueryWrapper<MerchantKeyPairPo>()
                        .eq(MerchantKeyPairPo::getMerchantNo, merchantNo)
                        .orderByAsc(MerchantKeyPairPo::getType))
                .stream().map(entityConverter::toKeyPairDomain).toList();
    }

    @Override
    public Optional<MerchantKeyPairDo> findKeyPair(Integer merchantNo, int type) {
        return Optional.ofNullable(merchantKeyPairMapper.selectOne(
                        new LambdaQueryWrapper<MerchantKeyPairPo>()
                                .eq(MerchantKeyPairPo::getMerchantNo, merchantNo)
                                .eq(MerchantKeyPairPo::getType, type)))
                .map(entityConverter::toKeyPairDomain);
    }
}
