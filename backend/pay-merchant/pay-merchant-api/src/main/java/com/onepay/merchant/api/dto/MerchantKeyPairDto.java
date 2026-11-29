package com.onepay.merchant.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户密钥对契约：仅含公钥与是否有私钥标记，绝不含私钥；
 * 私钥仅经管理端 HTTP 下载端点（附件）获取，不进本契约。
 */
@Data
public class MerchantKeyPairDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 密钥对类型：1-商户密钥对 2-平台密钥对
     */
    private Integer type;

    /**
     * 类型描述
     */
    private String typeDesc;

    /**
     * 公钥（Base64 X.509）
     */
    private String publicKey;

    /**
     * 是否有私钥记录
     */
    private Boolean hasPrivateKey;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
