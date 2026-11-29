package com.onepay.merchant.adapter.converter;

import com.onepay.merchant.adapter.vo.MerchantChangeRequestVo;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 商户变更流水出站转换器（adapter 层）：领域对象（数据载体）→ 前端视图 Vo。
 */
@Mapper(componentModel = "spring")
public interface MerchantChangeRequestVoConverter {

    /**
     * 领域对象 → 变更流水视图：changeType/status 与描述均由领域枚举派生。
     */
    @Mapping(target = "changeType", expression = "java(request.getChangeType() == null ? null : request.getChangeType().getCode())")
    @Mapping(target = "changeTypeDesc", expression = "java(request.getChangeType() == null ? null : request.getChangeType().getDesc())")
    @Mapping(target = "status", expression = "java(request.getStatus() == null ? null : request.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(request.getStatus() == null ? null : request.getStatus().getDesc())")
    MerchantChangeRequestVo toVo(MerchantChangeRequestDo request);
}
