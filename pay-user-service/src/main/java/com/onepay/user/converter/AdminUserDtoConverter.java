package com.onepay.user.converter;

import com.onepay.user.common.enums.AdminRole;
import com.onepay.user.common.enums.AdminUserStatus;
import com.onepay.user.dto.AdminUserRespDTO;
import com.onepay.user.persistence.entity.AdminUserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 管理端用户 DTO 转换器：单源实体 → 响应视图。
 * <p>role/roleDesc、status/statusDesc 均取自该实体的域枚举码。
 * 密码哈希（passwordHash）无目标字段，绝不进 DTO。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserDtoConverter {

    /**
     * role code → 角色描述：null → null（AdminRole.fromCode 对 null 返回 null）
     */
    @Named("roleDesc")
    default String mapRoleDesc(Integer code) {
        AdminRole role = AdminRole.fromCode(code);
        return role == null ? null : role.getDesc();
    }

    /**
     * status code → 状态描述：null → null（AdminUserStatus.fromCode 对 null 返回 null）
     */
    @Named("statusDesc")
    default String mapStatusDesc(Integer code) {
        AdminUserStatus status = AdminUserStatus.fromCode(code);
        return status == null ? null : status.getDesc();
    }

    /**
     * 实体 → 管理端用户完整视图：roleDesc/statusDesc 派生；密码哈希绝不透出。
     */
    @Mapping(target = "roleDesc", source = "role", qualifiedByName = "roleDesc")
    @Mapping(target = "statusDesc", source = "status", qualifiedByName = "statusDesc")
    AdminUserRespDTO toDTO(AdminUserEntity entity);
}
