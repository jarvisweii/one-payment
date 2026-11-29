package com.onepay.merchant.converter;

import com.onepay.merchant.common.enums.MerchantStatus;
import com.onepay.merchant.dto.MerchantKeyPairDTO;
import com.onepay.merchant.dto.MerchantRespDTO;
import com.onepay.merchant.persistence.entity.MerchantEntity;
import com.onepay.merchant.persistence.entity.MerchantKeyPairEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 商户 DTO 转换器：单源实体 → 响应视图。
 * <p>status/statusDesc 均取自该实体的域状态码。密钥对视图仅映射公钥与
 * hasPrivateKey 标记（privateKey 一律不进 DTO，杜绝私钥外泄到 JSON 路径）。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantDtoConverter {

    /**
     * status code → 状态描述：null → null（MerchantStatus.fromCode 对 null 返回 null）
     */
    @Named("statusDesc")
    default String mapStatusDesc(Integer code) {
        MerchantStatus status = MerchantStatus.fromCode(code);
        return status == null ? null : status.getDesc();
    }

    /**
     * 密钥对类型 code → 描述
     */
    @Named("keyTypeDesc")
    default String mapKeyTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case MerchantKeyPairEntity.TYPE_MERCHANT -> "商户密钥对";
            case MerchantKeyPairEntity.TYPE_PLATFORM -> "平台密钥对";
            default -> "未知类型";
        };
    }

    /**
     * 实体 → 商户完整视图：statusDesc 派生；keyPairs 留空由 service 按需填充。
     */
    @Mapping(target = "statusDesc", source = "status", qualifiedByName = "statusDesc")
    @Mapping(target = "keyPairs", ignore = true)
    MerchantRespDTO toDTO(MerchantEntity entity);

    /**
     * 密钥对实体 → 密钥对视图：publicKey 透出，hasPrivateKey 派生，
     * privateKey 无目标字段（MapStruct 自动忽略，私钥绝不出 DTO）。
     */
    @Mapping(target = "typeDesc", source = "type", qualifiedByName = "keyTypeDesc")
    @Mapping(target = "hasPrivateKey", expression = "java(entity.getPrivateKey() != null && !entity.getPrivateKey().isBlank())")
    MerchantKeyPairDTO toKeyPairDTO(MerchantKeyPairEntity entity);
}
