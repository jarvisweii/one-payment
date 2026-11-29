package com.onepay.user.adapter.dto;

import com.onepay.common.page.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 普通用户分页查询请求。
 * <p>继承 {@link PageRequest} 复用 page/size 绑定、缺省值与 JSR-380 校验；
 * 过滤字段全部可空（null 时不过滤）。</p>
 */
@Schema(description = "普通用户分页查询请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class CustomerUserPageQueryDto extends PageRequest {

    @Schema(description = "登录名/昵称，模糊匹配")
    private String username;

    @Schema(description = "真实姓名，模糊匹配")
    private String name;

    @Schema(description = "状态（1-正常 0-冻结），精确匹配")
    private Integer status;

    @Schema(description = "所属商户编号，精确匹配")
    private Integer merchantNo;
}
