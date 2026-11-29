package com.onepay.merchant.infrastructure.converter;

import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.enums.MerchantChangeType;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.infrastructure.persistence.entity.MerchantChangeRequestPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 商户变更流水持久化转换器（infrastructure 层）：领域对象（数据载体）↔ 持久化对象。
 * <p>id / created_at / updated_at / deleted_at 为实体侧独有，写侧一律 ignore；
 * createdAt 仅 Po → Do 注入。类型 / 状态枚举与码互转显式表达。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantChangeRequestPoConverter {

    /**
     * 领域对象 → 持久化对象（insert 场景）
     */
    @Mapping(target = "changeType", expression = "java(request.getChangeType() == null ? null : request.getChangeType().getCode())")
    @Mapping(target = "status", expression = "java(request.getStatus() == null ? null : request.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    MerchantChangeRequestPo toPo(MerchantChangeRequestDo request);

    /**
     * 领域对象 → 已存在持久化对象（审核结果更新场景）：不改主键与审计三列
     */
    @Mapping(target = "changeType", ignore = true)
    @Mapping(target = "status", expression = "java(request.getStatus() == null ? null : request.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updatePo(MerchantChangeRequestDo request, @MappingTarget MerchantChangeRequestPo po);

    /**
     * 持久化对象 → 领域对象：枚举经 fromCode 还原。
     */
    default MerchantChangeRequestDo toDo(MerchantChangeRequestPo po) {
        if (po == null) {
            return null;
        }
        MerchantChangeRequestDo request = new MerchantChangeRequestDo();
        request.setId(po.getId());
        request.setRequestNo(po.getRequestNo());
        request.setMerchantNo(po.getMerchantNo());
        request.setChangeType(MerchantChangeType.fromCode(po.getChangeType()));
        request.setName(po.getName());
        request.setContact(po.getContact());
        request.setPhone(po.getPhone());
        request.setEmail(po.getEmail());
        request.setFeeRate(po.getFeeRate());
        request.setRemark(po.getRemark());
        request.setStatus(MerchantChangeStatus.fromCode(po.getStatus()));
        request.setAuditBy(po.getAuditBy());
        request.setAuditTime(po.getAuditTime());
        request.setAuditRemark(po.getAuditRemark());
        request.setCreatedAt(po.getCreatedAt());
        return request;
    }
}
