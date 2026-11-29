package com.onepay.merchant.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 商户变更流水实体，映射 t_merchant_change_request。
 */
@Data
@TableName("t_merchant_change_request")
public class MerchantChangeRequestPo {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 变更流水号，平台生成，全局唯一
     */
    private String requestNo;

    /**
     * 商户编号：更新时为目标商户；创建时为空（审核通过时生成）
     */
    private Integer merchantNo;

    /**
     * 变更类型：1-创建 2-更新
     */
    private Integer changeType;

    /**
     * 商户名称（变更内容快照）
     */
    private String name;

    /**
     * 联系人（变更内容快照）
     */
    private String contact;

    /**
     * 联系电话（变更内容快照）
     */
    private String phone;

    /**
     * 联系邮箱（变更内容快照）
     */
    private String email;

    /**
     * 费率，万分比（变更内容快照）
     */
    private Integer feeRate;

    /**
     * 备注（变更内容快照）
     */
    private String remark;

    /**
     * 审核状态：0-待审核 1-已通过 2-已拒绝
     */
    private Integer status;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核备注（拒绝原因等）
     */
    private String auditRemark;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 删除时间，NULL 表示未删除
     */
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
