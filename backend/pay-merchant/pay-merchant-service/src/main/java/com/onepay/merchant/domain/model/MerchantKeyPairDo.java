package com.onepay.merchant.domain.model;

import java.time.LocalDateTime;

/**
 * 商户密钥对领域模型（每商户每类型一行）：商户对 + 平台对，不可变值对象。
 * <p>私钥仅在平台侧流转（落库与下载端点出参），绝不出现在响应 DTO。</p>
 */
public class MerchantKeyPairDo {

    /**
     * 密钥对类型：1-商户密钥对 2-平台密钥对（常量唯一权威，实体与视图均引用此处）
     */
    public static final int TYPE_MERCHANT = 1;
    public static final int TYPE_PLATFORM = 2;

    private final Integer merchantNo;
    private final Integer type;
    private final String publicKey;
    private final String privateKey;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    private MerchantKeyPairDo(Integer merchantNo, Integer type, String publicKey,
                            String privateKey, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.merchantNo = merchantNo;
        this.type = type;
        this.publicKey = publicKey;
        this.privateKey = privateKey;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * 生成密钥对（审核通过场景）：类型仅限商户对/平台对，公私钥均不可为空。
     */
    public static MerchantKeyPairDo create(Integer merchantNo, int type, String publicKey, String privateKey) {
        if (type != TYPE_MERCHANT && type != TYPE_PLATFORM) {
            throw new IllegalArgumentException("未知密钥对类型: " + type);
        }
        if (publicKey == null || publicKey.isBlank() || privateKey == null || privateKey.isBlank()) {
            throw new IllegalArgumentException("密钥对内容不能为空");
        }
        return new MerchantKeyPairDo(merchantNo, type, publicKey, privateKey, null, null);
    }

    /**
     * 重构工厂：仅供持久化层重建领域对象，绕过创建校验，字段（含 null）原样赋值。
     * createdAt/updatedAt 为读侧展示字段（响应视图需要），写侧由持久层维护。
     */
    public static MerchantKeyPairDo restore(Integer merchantNo, Integer type, String publicKey,
                                          String privateKey, LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new MerchantKeyPairDo(merchantNo, type, publicKey, privateKey, createdAt, updatedAt);
    }

    public Integer getMerchantNo() {
        return merchantNo;
    }

    public Integer getType() {
        return type;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public String getPrivateKey() {
        return privateKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
