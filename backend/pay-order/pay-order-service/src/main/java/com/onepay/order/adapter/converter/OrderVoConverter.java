package com.onepay.order.adapter.converter;

import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;
import com.onepay.order.domain.enums.OrderType;
import com.onepay.order.domain.model.OrderDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 订单出站转换器（adapter 层；分表口径 2026-10-23）：领域模型 → 前端视图 Vo。
 * <p>入参组装在 app 层直接委托领域静态工厂 {@code OrderDo.create}（见 OrderAppServiceImpl），
 * 不经本转换器。输出侧单源取自领域模型，status/statusDesc 由域状态枚举派生。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderVoConverter {

    /**
     * 领域模型 → 创建响应视图（统一扁平口径：orderType 固定 1-订单）。
     */
    default OrderCreateVo toCreateVo(OrderDo order) {
        return OrderCreateVo.builder()
                .orderType(OrderType.ORDER.getCode())
                .orderNo(order.getOrderNo())
                .outTradeNo(order.getOutTradeNo())
                .merchantNo(order.getMerchantNo())
                .amount(order.getAmount())
                .status(order.getStatus().getCode())
                .statusDesc(order.getStatus().getDesc())
                .build();
    }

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
