package com.onepay.user.converter;

import com.onepay.user.common.enums.AdminRole;
import com.onepay.user.common.enums.AdminUserStatus;
import com.onepay.user.domain.AdminUser;
import com.onepay.user.persistence.entity.AdminUserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 管理端用户领域模型（{@link AdminUser}）↔ 持久化实体（{@link AdminUserEntity}）单源转换器。
 * <p>id/审计三列为实体侧独有，映射时一律 ignore；重建方向经 {@link AdminUser#restore}
 * 重构工厂，绕过创建校验。</p>
 */
@Mapper(componentModel = "spring")
public interface AdminUserEntityConverter {

    /**
     * 领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）；
     * role/status 写域枚举码
     */
    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getCode())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    AdminUserEntity toEntity(AdminUser user);

    /**
     * 领域对象当前状态同步到已存在实体（编辑/启停/改密推进场景）：不改主键与审计三列。
     */
    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getCode())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "lastLoginAt", source = "lastLoginAt")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updateEntity(AdminUser user, @MappingTarget AdminUserEntity entity);

    /**
     * 实体 → 领域对象：经 restore 重构工厂重建，不做创建校验；
     * 枚举由 code 经 fromCode 还原。
     */
    default AdminUser fromEntity(AdminUserEntity entity) {
        if (entity == null) {
            return null;
        }
        return AdminUser.restore(entity.getId(), entity.getUsername(), entity.getName(),
                AdminRole.fromCode(entity.getRole()), entity.getEmail(), entity.getPhone(),
                entity.getPasswordHash(), AdminUserStatus.fromCode(entity.getStatus()),
                entity.getLastLoginAt());
    }
}
