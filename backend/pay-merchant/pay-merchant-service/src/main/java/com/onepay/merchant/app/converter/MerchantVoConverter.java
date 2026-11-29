package com.onepay.merchant.app.converter;

import com.onepay.merchant.adapter.vo.MerchantKeyPairVo;
import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * 商户 DTO 转换器（app 层出参组装）：领域模型 → 响应视图。
 * <p>status/statusDesc 取自领域状态枚举派生。密钥对视图仅映射公钥与
 * hasPrivateKey 标记（privateKey 一律不进 DTO，杜绝私钥外泄到 JSON 路径）。</p>
 */
@Mapper(componentModel = "spring")
public interface MerchantVoConverter {

    /**
     * 密钥对类型 code → 描述
     */
    @Named("keyTypeDesc")
    default String mapKeyTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case MerchantKeyPairDo.TYPE_MERCHANT -> "商户密钥对";
            case MerchantKeyPairDo.TYPE_PLATFORM -> "平台密钥对";
            default -> "未知类型";
        };
    }

    /**
     * 领域模型 → 商户完整视图：status/statusDesc 派生；keyPairs 留空由 app 层按需填充。
     */
    @Mapping(target = "status", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getCode())")
    @Mapping(target = "statusDesc", expression = "java(merchant.getStatus() == null ? null : merchant.getStatus().getDesc())")
    @Mapping(target = "keyPairs", ignore = true)
    MerchantVo toVo(MerchantDo merchant);

    /**
     * 密钥对领域模型 → 密钥对视图：publicKey 透出，hasPrivateKey 派生，
     * privateKey 无目标字段（MapStruct 自动忽略，私钥绝不出 DTO）。
     */
    @Mapping(target = "typeDesc", source = "type", qualifiedByName = "keyTypeDesc")
    @Mapping(target = "hasPrivateKey", expression = "java(keyPair.getPrivateKey() != null && !keyPair.getPrivateKey().isBlank())")
    MerchantKeyPairVo toKeyPairVo(MerchantKeyPairDo keyPair);
}
