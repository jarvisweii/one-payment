package com.onepay.user.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 普通用户响应视图（管理端统一出参：分页/新增/编辑/启停均复用）。
 */
@Schema(description = "普通用户响应")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerUserVo {

    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "用户编号，平台生成，全局唯一")
    private Integer userNo;

    @Schema(description = "登录名/昵称")
    private String username;

    @Schema(description = "真实姓名")
    private String name;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "联系邮箱")
    private String email;

    @Schema(description = "状态：1-正常 0-冻结")
    private Integer status;

    @Schema(description = "状态描述")
    private String statusDesc;

    @Schema(description = "所属商户编号，关联 t_merchant.merchant_no")
    private Integer merchantNo;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
