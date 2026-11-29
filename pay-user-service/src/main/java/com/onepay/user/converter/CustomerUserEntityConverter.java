package com.onepay.user.converter;

import com.onepay.user.common.enums.CustomerUserStatus;
import com.onepay.user.domain.CustomerUser;
import com.onepay.user.persistence.entity.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 普通用户领域模型（{@link CustomerUser}）↔ 持久化实体（{@link UserEntity}）单源转换器。
 * <p>id/审计三列为实体侧独有，映射时一律 ignore；重建方向经 {@link CustomerUser#restore}
 * 重构工厂，绕过创建校验。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserEntityConverter {

    /**
     * 领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）；
     * status 写域状态码
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    UserEntity toEntity(CustomerUser user);

    /**
     * 领域对象当前状态同步到已存在实体（编辑/启停推进场景）：不改主键与审计三列。
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updateEntity(CustomerUser user, @MappingTarget UserEntity entity);

    /**
     * 实体 → 领域对象：经 restore 重构工厂重建，不做创建校验；
     * 域状态由 status code 经 {@link CustomerUserStatus#fromCode} 还原。
     */
    default CustomerUser fromEntity(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        return CustomerUser.restore(entity.getId(), entity.getUserNo(), entity.getUsername(),
                entity.getName(), entity.getPhone(), entity.getEmail(),
                CustomerUserStatus.fromCode(entity.getStatus()), entity.getMerchantNo(), entity.getRemark());
    }
}
