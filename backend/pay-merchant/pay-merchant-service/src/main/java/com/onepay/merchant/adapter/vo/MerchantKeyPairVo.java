package com.onepay.merchant.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商户密钥对视图：仅含公钥与是否有私钥标记，绝不下发私钥；
 * 私钥仅经密钥下载端点（附件）获取。
 */
@Schema(description = "商户密钥对视图（仅公钥）")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MerchantKeyPairVo {

    @Schema(description = "密钥对类型：1-商户密钥对 2-平台密钥对")
    private Integer type;

    @Schema(description = "类型描述")
    private String typeDesc;

    @Schema(description = "公钥（Base64 X.509）")
    private String publicKey;

    @Schema(description = "是否有私钥记录")
    private Boolean hasPrivateKey;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
