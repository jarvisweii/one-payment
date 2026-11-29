package com.onepay.user.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑普通用户请求：name/phone/email/remark；userNo/username/merchantNo 不可经此修改，status 不可经此端点修改。
 */
@Schema(description = "编辑普通用户请求")
@Data
public class CustomerUserUpdateReqDto {

    @Schema(description = "真实姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名最长64字符")
    private String name;

    @Schema(description = "手机号")
    @Size(max = 32, message = "手机号最长32字符")
    private String phone;

    @Schema(description = "联系邮箱")
    @Email(message = "邮箱格式非法")
    private String email;

    @Schema(description = "备注")
    @Size(max = 256, message = "备注最长256字符")
    private String remark;
}
