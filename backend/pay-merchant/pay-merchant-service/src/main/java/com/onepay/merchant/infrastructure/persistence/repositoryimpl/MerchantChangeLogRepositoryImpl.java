package com.onepay.merchant.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeLogDo;
import com.onepay.merchant.domain.repository.MerchantChangeLogRepository;
import com.onepay.merchant.infrastructure.converter.MerchantChangeLogPoConverter;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantChangeLogPo;
import com.onepay.merchant.infrastructure.persistence.mapper.MerchantChangeLogMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 商户变更流水仓储实现（infrastructure 层）：查询构造收敛在此，
 * entity ↔ 领域对象转换经 {@link MerchantChangeLogPoConverter} 完成。
 */
@Repository
@RequiredArgsConstructor
public class MerchantChangeLogRepositoryImpl implements MerchantChangeLogRepository {

    private final MerchantChangeLogMapper changeRequestMapper;
    private final MerchantChangeLogPoConverter poConverter;

    @Override
    public void save(MerchantChangeLogDo request) {
        MerchantChangeLogPo po = poConverter.toPo(request);
        changeRequestMapper.insert(po);
        request.setId(po.getId());
    }

    @Override
    public void update(MerchantChangeLogDo request) {
        MerchantChangeLogPo po = changeRequestMapper.selectById(request.getId());
        if (po == null) {
            throw new IllegalStateException("变更流水不存在: id=" + request.getId());
        }
        poConverter.updatePo(request, po);
        changeRequestMapper.updateById(po);
    }

    @Override
    public Optional<MerchantChangeLogDo> findByRequestNo(String requestNo) {
        return Optional.ofNullable(changeRequestMapper.selectOne(
                        new LambdaQueryWrapper<MerchantChangeLogPo>()
                                .eq(MerchantChangeLogPo::getRequestNo, requestNo)))
                .map(poConverter::toDo);
    }

    @Override
    public Optional<MerchantChangeLogDo> findById(Long id) {
        return Optional.ofNullable(changeRequestMapper.selectById(id)).map(poConverter::toDo);
    }

    @Override
    public boolean existsPendingByMerchantNo(Integer merchantNo) {
        return changeRequestMapper.selectCount(new LambdaQueryWrapper<MerchantChangeLogPo>()
                .eq(MerchantChangeLogPo::getMerchantNo, merchantNo)
                .eq(MerchantChangeLogPo::getStatus, MerchantChangeStatus.PENDING.getCode())) > 0;
    }

    @Override
    public PageResult<MerchantChangeLogDo> page(int page, int size, MerchantChangeStatus status) {
        LambdaQueryWrapper<MerchantChangeLogPo> wrapper = new LambdaQueryWrapper<MerchantChangeLogPo>()
                .eq(status != null, MerchantChangeLogPo::getStatus, status)
                .orderByDesc(MerchantChangeLogPo::getCreatedAt);
        Page<MerchantChangeLogPo> result =
                changeRequestMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(poConverter::toDo).toList());
    }
}
