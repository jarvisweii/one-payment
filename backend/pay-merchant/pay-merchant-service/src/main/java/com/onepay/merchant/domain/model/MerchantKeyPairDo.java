package com.onepay.merchant.domain.model;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户密钥对领域对象（数据载体）：每商户每类型一行（商户对 + 平台对）。
 * <p>私钥仅在平台侧流转（落库与下载端点出参），绝不出现在响应 Vo。
 * 生成与校验规则由领域服务承载；层间转换统一由 MapStruct converter 完成。</p>
 */
@Data
public class MerchantKeyPairDo {

    /**
     * 密钥对类型：1-商户密钥对 2-平台密钥对（常量唯一权威，实体与视图均引用此处）
     */
    public static final int TYPE_MERCHANT = 1;
    public static final int TYPE_PLATFORM = 2;

    /**
     * 商户编号
     */
    private Integer merchantNo;

    /**
     * 密钥对类型
     */
    private Integer type;

    /**
     * 公钥（Base64 X.509）
     */
    private String publicKey;

    /**
     * 私钥（Base64 PKCS#8，平台侧存储）
     */
    private String privateKey;

    /**
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime updatedAt;
}
