package com.onepay.order.infrastructure.converter;

import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.infrastructure.persistence.entity.OrderPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 领域模型（{@link OrderDo}）↔ 持久化实体（{@link OrderPo}）单源转换器
 * （分表口径 2026-10-23）：一行实体承载订单全部字段，status 为订单域状态码。
 * <p>id/审计三列为实体侧独有，写侧映射一律 ignore（createdAt/updatedAt 在领域模型为
 * 读侧展示字段，仅 fromEntity 方向注入）；重建方向经 {@link OrderDo#restore}
 * 重构工厂，绕过创建校验。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderPoConverter {

    /**
     * 领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）；
     * status 写域状态码（{@link OrderStatus#getCode()}）
     */
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "merchantNo", source = "merchantNo")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    OrderPo toEntity(OrderDo order);

    /**
     * 领域对象当前状态同步到已存在实体（支付状态推进场景）：不改主键与审计列。
     */
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "merchantNo", source = "merchantNo")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updateEntity(OrderDo order, @MappingTarget OrderPo entity);

    /**
     * 实体 → 领域对象：经 restore 重构工厂重建，不做创建校验；
     * 域状态由 status code 经 {@link OrderStatus#fromCode} 还原。
     */
    default OrderDo fromEntity(OrderPo entity) {
        if (entity == null) {
            return null;
        }
        return OrderDo.restore(entity.getId(), entity.getOrderNo(), entity.getMerchantNo(),
                entity.getOutTradeNo(), entity.getPayChannel(), entity.getPayType(),
                OrderStatus.fromCode(entity.getStatus()), entity.getAmount(), entity.getRefundAmount(),
                entity.getCurrency(), entity.getSubject(), entity.getNotifyUrl(),
                entity.getChannelOrderNo(), entity.getErrCode(), entity.getErrMsg(),
                entity.getExpireTime(), entity.getPayTime(), entity.getCloseTime(),
                entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
