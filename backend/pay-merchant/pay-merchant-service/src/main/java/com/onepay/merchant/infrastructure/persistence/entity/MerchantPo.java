package com.onepay.merchant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户实体，映射 t_merchant（status 为商户域状态码 0-3）。
 */
@Data
@TableName("t_merchant")
public class MerchantPo {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 商户编号，平台生成，全局唯一
     */
    private Integer merchantNo;

    /**
     * 商户名称
     */
    private String name;

    /**
     * 联系人
     */
    private String contact;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 费率，万分比（60=0.6%）
     */
    private Integer feeRate;

    /**
     * 平台分配的应用ID（登录/签名主体）
     */
    private String appId;

    /**
     * 商户状态：0-待审核 1-启用 2-禁用 3-审核拒绝
     */
    private Integer status;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 备注
     */
    private String remark;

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
