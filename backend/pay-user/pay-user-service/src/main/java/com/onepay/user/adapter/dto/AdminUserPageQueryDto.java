package com.onepay.user.adapter.dto;

import com.onepay.common.page.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理端用户分页查询请求。
 * <p>继承 {@link PageRequest} 复用 page/size 绑定、缺省值与 JSR-380 校验；
 * 过滤字段全部可空（null 时不过滤）。</p>
 */
@Schema(description = "管理端用户分页查询请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminUserPageQueryDto extends PageRequest {

    @Schema(description = "用户名，模糊匹配")
    private String username;

    @Schema(description = "姓名，模糊匹配")
    private String name;

    @Schema(description = "角色（1-管理员 2-运营），精确匹配")
    private Integer role;

    @Schema(description = "状态（1-启用 0-禁用），精确匹配")
    private Integer status;
}
