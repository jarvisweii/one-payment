package com.onepay.merchant.infrastructure.converter;

import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantKeyPairPo;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 领域模型（{@link MerchantDo}）↔ 持久化实体（{@link MerchantPo}）单源转换器。
 * <p>id/审计三列为实体侧独有，写侧映射一律 ignore（createdAt/updatedAt 在领域模型为
 * 读侧展示字段，仅 fromEntity 方向注入）；重建方向经 {@link MerchantDo#restore}
 * 重构工厂，绕过创建校验。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantPoConverter {

    /**
     * 领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）；
     * status 写域状态码（{@link MerchantStatus#getCode()}）
     */
    @Mapping(target = "status", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "auditTime", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    MerchantPo toEntity(MerchantDo merchant);

    /**
     * 领域对象当前状态同步到已存在实体（审核/启停推进场景）：不改主键与审计三列；
     * auditTime 属域行为产物，随行为同步写入实体。
     */
    @Mapping(target = "status", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updateEntity(MerchantDo merchant, @MappingTarget MerchantPo entity);

    /**
     * 实体 → 领域对象：经 restore 重构工厂重建，不做创建校验；
     * 域状态由 status code 经 {@link MerchantStatus#fromCode} 还原。
     */
    default MerchantDo fromEntity(MerchantPo entity) {
        if (entity == null) {
            return null;
        }
        return MerchantDo.restore(entity.getId(), entity.getMerchantNo(), entity.getName(),
                entity.getContact(), entity.getPhone(), entity.getEmail(), entity.getFeeRate(),
                entity.getAppId(), MerchantStatus.fromCode(entity.getStatus()), entity.getRemark(),
                entity.getAuditTime(), entity.getAuditBy(),
                entity.getCreatedAt(), entity.getUpdatedAt());
    }

    /**
     * 密钥对领域对象 → 实体（insert 场景：主键/审计/软删列留空由持久层处理）。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    MerchantKeyPairPo toKeyPairEntity(MerchantKeyPairDo keyPair);

    /**
     * 密钥对实体 → 领域对象：经 restore 重构工厂重建，不做创建校验。
     */
    default MerchantKeyPairDo toKeyPairDomain(MerchantKeyPairPo entity) {
        if (entity == null) {
            return null;
        }
        return MerchantKeyPairDo.restore(entity.getMerchantNo(), entity.getType(), entity.getPublicKey(),
                entity.getPrivateKey(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
