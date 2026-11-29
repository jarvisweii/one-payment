package com.onepay.merchant.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户密钥对实体，映射 t_merchant_key_pair（每商户每类型一行，uk_merchant_no 唯一）。
 * <p>private_key 为 PKCS#8 Base64 明文存储——本服务暂不做列级加密，留待安全批次。</p>
 */
@Data
@TableName("t_merchant_key_pair")
public class MerchantKeyPairEntity {

    /**
     * 密钥对类型：1-商户密钥对 2-平台密钥对
     */
    public static final int TYPE_MERCHANT = 1;
    public static final int TYPE_PLATFORM = 2;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 商户编号，关联 t_merchant.merchant_no
     */
    private Integer merchantNo;

    /**
     * 密钥对类型：1-商户密钥对 2-平台密钥对
     */
    private Integer type;

    /**
     * 公钥，Base64（X.509）
     */
    private String publicKey;

    /**
     * 私钥，Base64（PKCS#8），平台侧存储
     */
    private String privateKey;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 删除时间，NULL 表示未删除。
     * 使用 @TableLogic 映射 DATETIME 软删列：value="null" 期望逻辑未删除条件生成 deleted_at IS NULL，
     * delval="NOW()" 期望删除时写入当前时间。
     */
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
