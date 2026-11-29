package com.onepay.merchant.dto;

import com.onepay.merchant.domain.Merchant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增商户请求：status 由平台置 0 待审核；merchant_no/app_id 由平台生成。
 */
@Schema(description = "新增商户请求")
@Data
public class MerchantCreateReqDTO {

    @Schema(description = "商户名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "商户名称不能为空")
    @Size(max = 128, message = "商户名称最长128字符")
    private String name;

    @Schema(description = "联系人", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "联系人不能为空")
    @Size(max = 64, message = "联系人最长64字符")
    private String contact;

    @Schema(description = "联系电话", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "联系电话不能为空")
    @Size(max = 32, message = "联系电话最长32字符")
    private String phone;

    @Schema(description = "联系邮箱")
    @Email(message = "邮箱格式非法")
    private String email;

    @Schema(description = "费率，万分比（60=0.6%）", requiredMode = Schema.RequiredMode.REQUIRED)
    @Min(value = 0, message = "费率最小为0")
    @Max(value = 10000, message = "费率最大为10000")
    private Integer feeRate;

    @Schema(description = "备注")
    @Size(max = 256, message = "备注最长256字符")
    private String remark;

    /**
     * 组装领域对象（merchantNo/appId 由 service 生成后传入，经领域工厂校验与默认值）。
     */
    public Merchant toDomain(Integer merchantNo, String appId) {
        return Merchant.create(merchantNo, appId, name, contact, phone, email, feeRate, remark);
    }
}
