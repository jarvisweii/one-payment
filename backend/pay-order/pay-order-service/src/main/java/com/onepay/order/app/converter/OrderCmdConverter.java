package com.onepay.order.app.converter;

import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.domain.model.OrderDo;
import org.mapstruct.Mapper;

/**
 * 订单入站转换器（app 层）：创建命令 → 领域对象 Do。
 * <p>领域对象为数据载体，MapStruct 直接映射；单号、状态、默认值与校验由领域服务承载。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderCmdConverter {

    /**
     * 创建命令 → 订单草稿（orderNo / status / 默认值由领域服务赋值）
     */
    OrderDo toDo(OrderCreateCmd cmd);
}
