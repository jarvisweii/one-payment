package com.onepay.order.persistence.repository.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.persistence.mapper.OrderMapper;
import com.onepay.order.persistence.repository.OrderPageQuery;
import com.onepay.order.persistence.repository.OrderRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 订单仓储实现（分表口径 2026-10-23）：所有 LambdaQueryWrapper / 分页构造均收敛在此，
 * 向上屏蔽 Mapper 细节；读写均为 t_order 单表操作。
 * 唯一键冲突以 {@link DuplicateKeyException} 原样抛出，由调用方决定重试或报错语义。
 */
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderMapper orderMapper;

    @Override
    public void save(OrderEntity entity) {
        orderMapper.insert(entity);
    }

    @Override
    public void save(List<OrderEntity> entities) {
        orderMapper.insert(entities);
    }

    @Override
    public void update(OrderEntity entity) {
        orderMapper.updateById(entity);
    }

    @Override
    public Optional<OrderEntity> findByOrderNo(String orderNo) {
        return Optional.ofNullable(orderMapper.selectOne(
                new LambdaQueryWrapper<OrderEntity>()
                        .eq(OrderEntity::getOrderNo, orderNo)));
    }

    @Override
    public Optional<OrderEntity> findByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo) {
        return Optional.ofNullable(orderMapper.selectOne(
                new LambdaQueryWrapper<OrderEntity>()
                        .eq(OrderEntity::getMerchantNo, merchantNo)
                        .eq(OrderEntity::getOutTradeNo, outTradeNo)));
    }

    @Override
    public boolean existsByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo) {
        return orderMapper.selectCount(new LambdaQueryWrapper<OrderEntity>()
                .eq(OrderEntity::getMerchantNo, merchantNo)
                .eq(OrderEntity::getOutTradeNo, outTradeNo)) > 0;
    }

    @Override
    public List<String> existsAnyByMerchantNoAndOutTradeNos(Integer merchantNo, List<String> outTradeNos) {
        List<OrderEntity> entities = orderMapper.selectList(Wrappers.lambdaQuery(OrderEntity.class)
                .eq(OrderEntity::getMerchantNo, merchantNo)
                .in(OrderEntity::getOutTradeNo, outTradeNos)
        );

        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        return entities.stream().map(OrderEntity::getOutTradeNo).toList();
    }

    @Override
    public Page<OrderEntity> page(long page, long size, OrderPageQuery query) {
        LambdaQueryWrapper<OrderEntity> wrapper = new LambdaQueryWrapper<OrderEntity>()
                .eq(query.orderNo() != null, OrderEntity::getOrderNo, query.orderNo())
                .eq(query.merchantNo() != null, OrderEntity::getMerchantNo, query.merchantNo())
                .eq(query.outTradeNo() != null, OrderEntity::getOutTradeNo, query.outTradeNo())
                .eq(query.status() != null, OrderEntity::getStatus, query.status())
                .eq(query.payChannel() != null, OrderEntity::getPayChannel, query.payChannel())
                .eq(query.payType() != null, OrderEntity::getPayType, query.payType())
                .like(query.subject() != null && !query.subject().isBlank(),
                        OrderEntity::getSubject, query.subject())
                .eq(query.channelOrderNo() != null, OrderEntity::getChannelOrderNo, query.channelOrderNo())
                .ge(query.createdAtFrom() != null, OrderEntity::getCreatedAt, query.createdAtFrom())
                .le(query.createdAtTo() != null, OrderEntity::getCreatedAt, query.createdAtTo())
                .orderByDesc(OrderEntity::getCreatedAt);
        return orderMapper.selectPage(new Page<>(page, size), wrapper);
    }
}
