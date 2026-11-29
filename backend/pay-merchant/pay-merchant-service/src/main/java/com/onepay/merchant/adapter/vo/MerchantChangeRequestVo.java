package com.onepay.merchant.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商户变更流水视图（创建 / 更新申请与审核结果出参）。
 */
@Schema(description = "商户变更流水")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MerchantChangeRequestVo {

    @Schema(description = "变更流水号")
    private String requestNo;

    @Schema(description = "商户编号：更新时为目标商户；创建时为空（审核通过后生成）")
    private Integer merchantNo;

    @Schema(description = "变更类型：1-创建 2-更新")
    private Integer changeType;

    @Schema(description = "变更类型描述")
    private String changeTypeDesc;

    @Schema(description = "商户名称（变更内容）")
    private String name;

    @Schema(description = "联系人（变更内容）")
    private String contact;

    @Schema(description = "联系电话（变更内容）")
    private String phone;

    @Schema(description = "联系邮箱（变更内容）")
    private String email;

    @Schema(description = "费率，万分比（60=0.6%）（变更内容）")
    private Integer feeRate;

    @Schema(description = "备注（变更内容）")
    private String remark;

    @Schema(description = "审核状态：0-待审核 1-已通过 2-已拒绝")
    private Integer status;

    @Schema(description = "审核状态描述")
    private String statusDesc;

    @Schema(description = "审核人")
    private String auditBy;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "审核备注（拒绝原因等）")
    private String auditRemark;

    @Schema(description = "提交时间")
    private LocalDateTime createdAt;
}
