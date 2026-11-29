package com.onepay.user.infrastructure.converter;

import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.infrastructure.persistence.entity.CustomerUserPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 普通用户领域模型（{@link CustomerUserDo}）↔ 持久化实体（{@link CustomerUserPo}）单源转换器。
 * <p>id/审计三列为实体侧独有，写侧映射一律 ignore（createdAt/updatedAt 在领域模型为
 * 读侧展示字段，仅 fromEntity 方向注入）；重建方向经 {@link CustomerUserDo#restore}
 * 重构工厂，绕过创建校验。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserPoConverter {

    /**
     * 领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）；
     * status 写域状态码
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    CustomerUserPo toEntity(CustomerUserDo user);

    /**
     * 领域对象当前状态同步到已存在实体（编辑/启停推进场景）：不改主键与审计三列。
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updateEntity(CustomerUserDo user, @MappingTarget CustomerUserPo entity);

    /**
     * 实体 → 领域对象：经 restore 重构工厂重建，不做创建校验；
     * 域状态由 status code 经 {@link CustomerUserStatus#fromCode} 还原。
     */
    default CustomerUserDo fromEntity(CustomerUserPo entity) {
        if (entity == null) {
            return null;
        }
        return CustomerUserDo.restore(entity.getId(), entity.getUserNo(), entity.getUsername(),
                entity.getName(), entity.getPhone(), entity.getEmail(),
                CustomerUserStatus.fromCode(entity.getStatus()), entity.getMerchantNo(), entity.getRemark(),
                entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
