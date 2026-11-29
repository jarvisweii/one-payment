package com.onepay.merchant.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商户审核请求：approved=true 通过（→启用），false 拒绝（→审核拒绝）。
 */
@Schema(description = "商户审核请求")
@Data
public class MerchantAuditReqDto {

    @Schema(description = "是否通过：true-通过（启用） false-拒绝", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "approved不能为空")
    private Boolean approved;

    @Schema(description = "审核备注")
    @Size(max = 256, message = "备注最长256字符")
    private String remark;
}
