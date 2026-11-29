package com.onepay.merchant.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商户响应视图（管理端统一出参：分页/详情/编辑/审核/启停均复用）。
 * <p>密钥摘要（keyPairs）仅详情口径返回，仅含公钥与是否有私钥标记，绝不含私钥。</p>
 */
@Schema(description = "商户响应")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MerchantVo {

    @Schema(description = "商户ID")
    private Long id;

    @Schema(description = "商户编号")
    private Integer merchantNo;

    @Schema(description = "商户名称")
    private String name;

    @Schema(description = "联系人")
    private String contact;

    @Schema(description = "联系电话")
    private String phone;

    @Schema(description = "联系邮箱")
    private String email;

    @Schema(description = "费率，万分比（60=0.6%）")
    private Integer feeRate;

    @Schema(description = "平台分配的应用ID")
    private String appId;

    @Schema(description = "商户状态：0-待审核 1-启用 2-禁用 3-审核拒绝")
    private Integer status;

    @Schema(description = "商户状态描述")
    private String statusDesc;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "审核人")
    private String auditBy;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @Schema(description = "密钥对摘要（仅详情返回；仅公钥，绝无私钥）")
    private List<MerchantKeyPairVo> keyPairs;
}
