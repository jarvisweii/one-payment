package com.onepay.order.infrastructure.converter;

import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.infrastructure.persistence.entity.OrderPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 订单持久化转换器（infrastructure 层）：领域对象（数据载体）↔ 持久化对象。
 * <p>id / 审计三列为实体侧独有，写侧一律 ignore；createdAt / updatedAt 仅 Po → Do 注入。
 * 状态枚举与状态码互转显式表达。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderPoConverter {

    /**
     * 领域对象 → 持久化对象（insert 场景）
     */
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    OrderPo toPo(OrderDo order);

    /**
     * 领域对象 → 已存在持久化对象（更新场景）：不改主键与审计三列
     */
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updatePo(OrderDo order, @MappingTarget OrderPo po);

    /**
     * 持久化对象 → 领域对象：状态码经 fromCode 还原。
     */
    default OrderDo toDo(OrderPo po) {
        if (po == null) {
            return null;
        }
        OrderDo order = new OrderDo();
        order.setId(po.getId());
        order.setOrderNo(po.getOrderNo());
        order.setMerchantNo(po.getMerchantNo());
        order.setOutTradeNo(po.getOutTradeNo());
        order.setPayChannel(po.getPayChannel());
        order.setPayType(po.getPayType());
        order.setStatus(OrderStatus.fromCode(po.getStatus()));
        order.setAmount(po.getAmount());
        order.setRefundAmount(po.getRefundAmount());
        order.setCurrency(po.getCurrency());
        order.setSubject(po.getSubject());
        order.setNotifyUrl(po.getNotifyUrl());
        order.setChannelOrderNo(po.getChannelOrderNo());
        order.setErrCode(po.getErrCode());
        order.setErrMsg(po.getErrMsg());
        order.setExpireTime(po.getExpireTime());
        order.setPayTime(po.getPayTime());
        order.setCloseTime(po.getCloseTime());
        order.setCreatedAt(po.getCreatedAt());
        order.setUpdatedAt(po.getUpdatedAt());
        return order;
    }
}
