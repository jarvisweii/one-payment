package com.onepay.order.adapter.converter;

import com.onepay.common.constant.StringConstant;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.dto.OrderPageQueryDto;
import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 订单入站转换器（adapter 层）：HTTP 契约 Dto → app 层 Cmd / Query。
 * <p>时间字符串（yyyy-MM-dd HH:mm:ss）在此解析为 LocalDateTime；
 * 创建校验由领域工厂 {@code OrderDo.create} 在 app 编排层承载。</p>
 */
@Mapper(componentModel = "spring")
public interface OrderDtoConverter {

    /**
     * 日期时间解析格式（取自通用常量）
     */
    DateTimeFormatter FMT = DateTimeFormatter.ofPattern(StringConstant.DATE_TIME_PATTERN);

    /**
     * 创建订单请求 → 创建命令
     */
    OrderCreateCmd toCmd(OrderCreateReqDto dto);

    /**
     * 分页查询请求 → app 层查询（时间字符串解析）
     */
    @Mapping(target = "createdAtFrom", source = "createdAtFrom")
    @Mapping(target = "createdAtTo", source = "createdAtTo")
    default OrderPageQuery toQuery(OrderPageQueryDto dto) {
        return new OrderPageQuery(
                dto.getPage(),
                dto.getSize(),
                dto.getOrderNo(),
                dto.getMerchantNo(),
                dto.getOutTradeNo(),
                dto.getStatus(),
                dto.getPayChannel(),
                dto.getPayType(),
                dto.getSubject(),
                dto.getChannelOrderNo(),
                dto.getCreatedAtFrom() == null ? null
                        : LocalDateTime.parse(dto.getCreatedAtFrom(), FMT),
                dto.getCreatedAtTo() == null ? null
                        : LocalDateTime.parse(dto.getCreatedAtTo(), FMT));
    }
}
