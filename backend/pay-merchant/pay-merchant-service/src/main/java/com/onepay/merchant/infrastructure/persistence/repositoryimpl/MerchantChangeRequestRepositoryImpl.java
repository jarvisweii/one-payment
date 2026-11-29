package com.onepay.merchant.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.repository.MerchantChangeRequestRepository;
import com.onepay.merchant.infrastructure.converter.MerchantChangeRequestPoConverter;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantChangeRequestPo;
import com.onepay.merchant.infrastructure.persistence.mapper.MerchantChangeRequestMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 商户变更流水仓储实现（infrastructure 层）：查询构造收敛在此，
 * entity ↔ 领域对象转换经 {@link MerchantChangeRequestPoConverter} 完成。
 */
@Repository
@RequiredArgsConstructor
public class MerchantChangeRequestRepositoryImpl implements MerchantChangeRequestRepository {

    private final MerchantChangeRequestMapper changeRequestMapper;
    private final MerchantChangeRequestPoConverter poConverter;

    @Override
    public void save(MerchantChangeRequestDo request) {
        MerchantChangeRequestPo po = poConverter.toPo(request);
        changeRequestMapper.insert(po);
        request.setId(po.getId());
    }

    @Override
    public void update(MerchantChangeRequestDo request) {
        MerchantChangeRequestPo po = changeRequestMapper.selectById(request.getId());
        if (po == null) {
            throw new IllegalStateException("变更流水不存在: id=" + request.getId());
        }
        poConverter.updatePo(request, po);
        changeRequestMapper.updateById(po);
    }

    @Override
    public Optional<MerchantChangeRequestDo> findByRequestNo(String requestNo) {
        return Optional.ofNullable(changeRequestMapper.selectOne(
                        new LambdaQueryWrapper<MerchantChangeRequestPo>()
                                .eq(MerchantChangeRequestPo::getRequestNo, requestNo)))
                .map(poConverter::toDo);
    }

    @Override
    public Optional<MerchantChangeRequestDo> findById(Long id) {
        return Optional.ofNullable(changeRequestMapper.selectById(id)).map(poConverter::toDo);
    }

    @Override
    public boolean existsPendingByMerchantNo(Integer merchantNo) {
        return changeRequestMapper.selectCount(new LambdaQueryWrapper<MerchantChangeRequestPo>()
                .eq(MerchantChangeRequestPo::getMerchantNo, merchantNo)
                .eq(MerchantChangeRequestPo::getStatus, MerchantChangeStatus.PENDING.getCode())) > 0;
    }

    @Override
    public PageResult<MerchantChangeRequestDo> page(int page, int size, MerchantChangeStatus status) {
        LambdaQueryWrapper<MerchantChangeRequestPo> wrapper = new LambdaQueryWrapper<MerchantChangeRequestPo>()
                .eq(status != null, MerchantChangeRequestPo::getStatus, status)
                .orderByDesc(MerchantChangeRequestPo::getCreatedAt);
        Page<MerchantChangeRequestPo> result =
                changeRequestMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(poConverter::toDo).toList());
    }
}
