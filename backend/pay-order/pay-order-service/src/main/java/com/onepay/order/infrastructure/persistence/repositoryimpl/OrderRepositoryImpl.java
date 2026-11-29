package com.onepay.order.infrastructure.persistence.repositoryimpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.OrderPageQuery;
import com.onepay.order.domain.repository.OrderRepository;
import com.onepay.order.domain.repository.PageResult;
import com.onepay.order.infrastructure.converter.OrderPoConverter;
import com.onepay.order.infrastructure.persistence.entity.OrderPo;
import com.onepay.order.infrastructure.persistence.mapper.OrderMapper;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 订单仓储实现（infrastructure 层；分表口径 2026-10-23）：所有 LambdaQueryWrapper / 分页构造
 * 收敛在此，entity ↔ 领域模型转换经 {@link OrderPoConverter} 完成，向上只暴露领域模型。
 * <p>读写均为 t_order 单表操作；唯一键冲突以 {@link DuplicateKeyException} 原样抛出，
 * 由调用方决定重试或报错语义。</p>
 */
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderMapper orderMapper;
    private final OrderPoConverter entityConverter;

    @Override
    public void save(OrderDo order) {
        OrderPo entity = entityConverter.toEntity(order);
        orderMapper.insert(entity);
        order.assignId(entity.getId());
    }

    @Override
    public void save(List<OrderDo> orders) {
        orders.forEach(order -> {
            OrderPo entity = entityConverter.toEntity(order);
            orderMapper.insert(entity);
            order.assignId(entity.getId());
        });
    }

    @Override
    public void update(OrderDo order) {
        OrderPo entity = entityConverter.toEntity(order);
        orderMapper.updateById(entity);
    }

    @Override
    public Optional<OrderDo> findByOrderNo(String orderNo) {
        return Optional.ofNullable(orderMapper.selectOne(
                        new LambdaQueryWrapper<OrderPo>()
                                .eq(OrderPo::getOrderNo, orderNo)))
                .map(entityConverter::fromEntity);
    }

    @Override
    public Optional<OrderDo> findByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo) {
        return Optional.ofNullable(orderMapper.selectOne(
                        new LambdaQueryWrapper<OrderPo>()
                                .eq(OrderPo::getMerchantNo, merchantNo)
                                .eq(OrderPo::getOutTradeNo, outTradeNo)))
                .map(entityConverter::fromEntity);
    }

    @Override
    public boolean existsByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo) {
        return orderMapper.selectCount(new LambdaQueryWrapper<OrderPo>()
                .eq(OrderPo::getMerchantNo, merchantNo)
                .eq(OrderPo::getOutTradeNo, outTradeNo)) > 0;
    }

    @Override
    public List<String> existsAnyByMerchantNoAndOutTradeNos(Integer merchantNo, List<String> outTradeNos) {
        List<OrderPo> entities = orderMapper.selectList(Wrappers.lambdaQuery(OrderPo.class)
                .eq(OrderPo::getMerchantNo, merchantNo)
                .in(OrderPo::getOutTradeNo, outTradeNos));

        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        return entities.stream().map(OrderPo::getOutTradeNo).toList();
    }

    @Override
    public PageResult<OrderDo> page(long page, long size, OrderPageQuery query) {
        LambdaQueryWrapper<OrderPo> wrapper = new LambdaQueryWrapper<OrderPo>()
                .eq(query.orderNo() != null, OrderPo::getOrderNo, query.orderNo())
                .eq(query.merchantNo() != null, OrderPo::getMerchantNo, query.merchantNo())
                .eq(query.outTradeNo() != null, OrderPo::getOutTradeNo, query.outTradeNo())
                .eq(query.status() != null, OrderPo::getStatus, query.status())
                .eq(query.payChannel() != null, OrderPo::getPayChannel, query.payChannel())
                .eq(query.payType() != null, OrderPo::getPayType, query.payType())
                .like(query.subject() != null && !query.subject().isBlank(),
                        OrderPo::getSubject, query.subject())
                .eq(query.channelOrderNo() != null, OrderPo::getChannelOrderNo, query.channelOrderNo())
                .ge(query.createdAtFrom() != null, OrderPo::getCreatedAt, query.createdAtFrom())
                .le(query.createdAtTo() != null, OrderPo::getCreatedAt, query.createdAtTo())
                .orderByDesc(OrderPo::getCreatedAt);
        Page<OrderPo> result = orderMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(entityConverter::fromEntity).toList());
    }
}
