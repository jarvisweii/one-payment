package com.onepay.user.converter;

import com.onepay.user.common.enums.CustomerUserStatus;
import com.onepay.user.dto.CustomerUserRespDTO;
import com.onepay.user.persistence.entity.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 普通用户 DTO 转换器：单源实体 → 响应视图。
 * <p>status/statusDesc 均取自该实体的域状态码。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserDtoConverter {

    /**
     * status code → 状态描述：null → null（CustomerUserStatus.fromCode 对 null 返回 null）
     */
    @Named("statusDesc")
    default String mapStatusDesc(Integer code) {
        CustomerUserStatus status = CustomerUserStatus.fromCode(code);
        return status == null ? null : status.getDesc();
    }

    /**
     * 实体 → 普通用户完整视图：statusDesc 派生。
     */
    @Mapping(target = "statusDesc", source = "status", qualifiedByName = "statusDesc")
    CustomerUserRespDTO toDTO(UserEntity entity);
}
