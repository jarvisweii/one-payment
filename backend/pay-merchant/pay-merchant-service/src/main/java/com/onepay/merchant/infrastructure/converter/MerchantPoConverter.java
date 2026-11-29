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
 * 商户持久化转换器（infrastructure 层）：领域对象（数据载体）↔ 持久化对象。
 * <p>id / 审计三列为实体侧独有，写侧一律 ignore；createdAt / updatedAt 为读侧展示字段，
 * 仅 Po → Do 方向注入。状态枚举与状态码的互转由 {@code expression} / default 方法显式表达。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantPoConverter {

    /**
     * 领域对象 → 持久化对象（insert 场景：主键 / 审计 / 软删列留空由持久层处理）
     */
    @Mapping(target = "status", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "auditTime", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    MerchantPo toPo(MerchantDo merchant);

    /**
     * 领域对象 → 已存在持久化对象（更新场景）：不改主键与审计三列；
     * auditTime 属于审核产物，随对象同步。
     */
    @Mapping(target = "status", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "auditTime", source = "auditTime")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updatePo(MerchantDo merchant, @MappingTarget MerchantPo po);

    /**
     * 持久化对象 → 领域对象：状态码经 fromCode 还原为领域枚举。
     */
    default MerchantDo toDo(MerchantPo po) {
        if (po == null) {
            return null;
        }
        MerchantDo merchant = new MerchantDo();
        merchant.setId(po.getId());
        merchant.setMerchantNo(po.getMerchantNo());
        merchant.setName(po.getName());
        merchant.setContact(po.getContact());
        merchant.setPhone(po.getPhone());
        merchant.setEmail(po.getEmail());
        merchant.setFeeRate(po.getFeeRate());
        merchant.setStatus(MerchantStatus.fromCode(po.getStatus()));
        merchant.setRemark(po.getRemark());
        merchant.setAuditTime(po.getAuditTime());
        merchant.setAuditBy(po.getAuditBy());
        merchant.setCreatedAt(po.getCreatedAt());
        merchant.setUpdatedAt(po.getUpdatedAt());
        return merchant;
    }

    /**
     * 密钥对领域对象 → 持久化对象（insert 场景：主键 / 审计 / 软删列留空由持久层处理）
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    MerchantKeyPairPo toKeyPairPo(MerchantKeyPairDo keyPair);

    /**
     * 密钥对持久化对象 → 领域对象
     */
    default MerchantKeyPairDo toKeyPairDo(MerchantKeyPairPo po) {
        if (po == null) {
            return null;
        }
        MerchantKeyPairDo keyPair = new MerchantKeyPairDo();
        keyPair.setMerchantNo(po.getMerchantNo());
        keyPair.setType(po.getType());
        keyPair.setPublicKey(po.getPublicKey());
        keyPair.setPrivateKey(po.getPrivateKey());
        keyPair.setCreatedAt(po.getCreatedAt());
        keyPair.setUpdatedAt(po.getUpdatedAt());
        return keyPair;
    }
}
