package com.onepay.user.infrastructure.converter;

import com.onepay.user.domain.enums.CustomerUserStatus;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.infrastructure.persistence.entity.CustomerUserPo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * 普通用户持久化转换器（infrastructure 层）：领域对象（数据载体）↔ 持久化对象。
 * <p>id / 审计三列为实体侧独有，写侧一律 ignore；createdAt / updatedAt 仅 Po → Do 注入。</p>
 */
@Mapper(componentModel = "spring")
public interface CustomerUserPoConverter {

    /**
     * 领域对象 → 持久化对象（insert 场景）
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    CustomerUserPo toPo(CustomerUserDo user);

    /**
     * 领域对象 → 已存在持久化对象（更新场景）：不改主键与审计三列
     */
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getCode())")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    void updatePo(CustomerUserDo user, @MappingTarget CustomerUserPo po);

    /**
     * 持久化对象 → 领域对象：状态码经 fromCode 还原。
     */
    default CustomerUserDo toDo(CustomerUserPo po) {
        if (po == null) {
            return null;
        }
        CustomerUserDo user = new CustomerUserDo();
        user.setId(po.getId());
        user.setUserNo(po.getUserNo());
        user.setUsername(po.getUsername());
        user.setName(po.getName());
        user.setPhone(po.getPhone());
        user.setEmail(po.getEmail());
        user.setStatus(CustomerUserStatus.fromCode(po.getStatus()));
        user.setMerchantNo(po.getMerchantNo());
        user.setRemark(po.getRemark());
        user.setCreatedAt(po.getCreatedAt());
        user.setUpdatedAt(po.getUpdatedAt());
        return user;
    }
}
