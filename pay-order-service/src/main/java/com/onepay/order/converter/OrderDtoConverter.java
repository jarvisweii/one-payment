package com.onepay.order.converter;

import com.onepay.order.common.enums.OrderStatus;
import com.onepay.order.dto.OrderCreateReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;
import com.onepay.order.persistence.entity.OrderEntity;
import com.onepay.order.service.domain.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 订单 DTO 转换器（分表口径 2026-10-23）：请求 DTO → 领域对象、单源实体 → 查询 DTO。
 * <p>输入侧组装委托领域静态工厂 {@code Order.create}：充血模型构造私有，
 * MapStruct 无法直接构造，故以 default 方法委托工厂。输出侧单源取自
 * {@link OrderEntity}，status/statusDesc 均取自该实体的域状态码。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderDtoConverter {

    /**
     * 请求 DTO → 领域对象：委托领域静态工厂 {@code Order.create} 承载校验与默认值。
     */
    default Order toDomain(OrderCreateReqDTO dto) {
        return dto.toDomain();
    }

    /**
     * status code → 状态描述：null → null（OrderStatus.fromCode 对 null 返回 null）
     */
    @Named("statusDesc")
    default String mapStatusDesc(Integer code) {
        OrderStatus status = OrderStatus.fromCode(code);
        return status == null ? null : status.getDesc();
    }

    /**
     * 实体 → 查询完整视图：status 取实体域状态码，statusDesc 派生。
     */
    @Mapping(target = "merchantNo", source = "merchantNo")
    @Mapping(target = "statusDesc", source = "status", qualifiedByName = "statusDesc")
    OrderQueryRespDTO toQueryDTO(OrderEntity entity);

    /**
     * 实体 → 查询列表精简视图：仅保留核心字段
     * （orderNo/merchantNo/amount/status(域)/statusDesc/subject/payChannel/createdAt），
     * 其余（outTradeNo/payType/refundAmount/currency/notifyUrl/channelOrderNo/errCode/errMsg/
     * expireTime/payTime/closeTime/updatedAt）ignore，构造器映射下这些组件为 null。
     */
    @Mapping(target = "outTradeNo", ignore = true)
    @Mapping(target = "payType", ignore = true)
    @Mapping(target = "refundAmount", ignore = true)
    @Mapping(target = "currency", ignore = true)
    @Mapping(target = "notifyUrl", ignore = true)
    @Mapping(target = "channelOrderNo", ignore = true)
    @Mapping(target = "errCode", ignore = true)
    @Mapping(target = "errMsg", ignore = true)
    @Mapping(target = "expireTime", ignore = true)
    @Mapping(target = "payTime", ignore = true)
    @Mapping(target = "closeTime", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "merchantNo", source = "merchantNo")
    @Mapping(target = "statusDesc", source = "status", qualifiedByName = "statusDesc")
    OrderQueryRespDTO toQuerySimpleDTO(OrderEntity entity);
}
