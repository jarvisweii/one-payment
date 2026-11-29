package com.onepay.user.dto;

import com.onepay.user.domain.CustomerUser;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增普通用户请求：status 由平台置 1 正常；user_no 由平台生成（数字编号）。
 */
@Schema(description = "新增普通用户请求")
@Data
public class CustomerUserCreateReqDTO {

    @Schema(description = "登录名/昵称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 64, message = "用户名最长64字符")
    private String username;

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

    @Schema(description = "所属商户编号，关联 t_merchant.merchant_no", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "所属商户编号不能为空")
    private Integer merchantNo;

    @Schema(description = "备注")
    @Size(max = 256, message = "备注最长256字符")
    private String remark;

    /**
     * 组装领域对象（userNo 由 service 生成后传入，经领域工厂校验与默认值）。
     */
    public CustomerUser toDomain(Integer userNo) {
        return CustomerUser.create(userNo, username, name, phone, email, merchantNo, remark);
    }
}
