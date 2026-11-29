package com.onepay.order.app.converter;

import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.domain.model.OrderDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 订单 DTO 转换器（app 层出参组装；分表口径 2026-10-23）：领域模型 → 查询视图。
 * <p>入参组装在 app 层直接委托领域静态工厂 {@code OrderDo.create}（见 OrderServiceImpl），
 * 不经本转换器。输出侧单源取自领域模型，status/statusDesc 由域状态枚举派生。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderVoConverter {

    /**
     * 领域模型 → 查询完整视图：status 取域状态码，statusDesc 派生。
     */
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(order.getStatus() == null ? null : order.getStatus().getDesc())")
    OrderQueryVo toQueryVo(OrderDo order);

    /**
     * 领域模型 → 查询列表精简视图：仅保留核心字段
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
    @Mapping(target = "status", expression = "java(order.getStatus() == null ? null : order.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(order.getStatus() == null ? null : order.getStatus().getDesc())")
    OrderQueryVo toQuerySimpleVo(OrderDo order);
}
