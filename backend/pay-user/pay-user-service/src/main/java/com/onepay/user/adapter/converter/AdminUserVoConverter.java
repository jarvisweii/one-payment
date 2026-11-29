package com.onepay.user.adapter.converter;

import com.onepay.user.adapter.vo.AdminUserVo;
import com.onepay.user.domain.model.AdminUserDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 管理端用户 DTO 转换器（app 层出参组装）：领域模型 → 响应视图。
 * <p>role/roleDesc、status/statusDesc 由领域枚举派生。
 * 密码哈希（passwordHash）无目标字段，绝不进 DTO。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserVoConverter {

    /**
     * 领域模型 → 管理端用户完整视图：roleDesc/statusDesc 派生；密码哈希绝不透出。
     */
    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getCode())")
    @Mapping(target = "roleDesc", expression = "java(user.getRole() == null ? null : user.getRole().getDesc())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(user.getStatus() == null ? null : user.getStatus().getDesc())")
    AdminUserVo toVo(AdminUserDo user);
}
