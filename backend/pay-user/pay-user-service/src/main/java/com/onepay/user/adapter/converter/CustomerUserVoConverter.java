package com.onepay.user.adapter.converter;

import com.onepay.user.adapter.vo.CustomerUserVo;
import com.onepay.user.domain.model.CustomerUserDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 普通用户 DTO 转换器（app 层出参组装）：领域模型 → 响应视图。
 * <p>status/statusDesc 由领域状态枚举派生。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserVoConverter {

    /**
     * 领域模型 → 普通用户完整视图：statusDesc 派生。
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(user.getStatus() == null ? null : user.getStatus().getDesc())")
    CustomerUserVo toVo(CustomerUserDo user);
}
