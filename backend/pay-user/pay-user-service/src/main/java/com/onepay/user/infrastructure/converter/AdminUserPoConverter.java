package com.onepay.user.infrastructure.converter;

import com.onepay.user.domain.enums.AdminRole;
import com.onepay.user.domain.enums.AdminUserStatus;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.infrastructure.persistence.entity.AdminUserPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 管理端用户持久化转换器（infrastructure 层）：领域对象（数据载体）↔ 持久化对象。
 * <p>id / 审计三列为实体侧独有，写侧一律 ignore；createdAt / updatedAt 仅 Po → Do 注入。
 * 角色 / 状态枚举与状态码互转显式表达。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserPoConverter {

    /**
     * 领域对象 → 持久化对象（insert 场景）
     */
    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getCode())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    AdminUserPo toPo(AdminUserDo user);

    /**
     * 领域对象 → 已存在持久化对象（更新场景）：不改主键与审计三列
     */
    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getCode())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "lastLoginAt", source = "lastLoginAt")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updatePo(AdminUserDo user, @MappingTarget AdminUserPo po);

    /**
     * 持久化对象 → 领域对象：枚举经 fromCode 还原。
     */
    default AdminUserDo toDo(AdminUserPo po) {
        if (po == null) {
            return null;
        }
        AdminUserDo user = new AdminUserDo();
        user.setId(po.getId());
        user.setUsername(po.getUsername());
        user.setName(po.getName());
        user.setRole(AdminRole.fromCode(po.getRole()));
        user.setEmail(po.getEmail());
        user.setPhone(po.getPhone());
        user.setPasswordHash(po.getPasswordHash());
        user.setStatus(AdminUserStatus.fromCode(po.getStatus()));
        user.setLastLoginAt(po.getLastLoginAt());
        user.setCreatedAt(po.getCreatedAt());
        user.setUpdatedAt(po.getUpdatedAt());
        return user;
    }
}
