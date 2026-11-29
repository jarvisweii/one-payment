package com.onepay.merchant.adapter.dto;

import com.onepay.common.page.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户分页查询请求。
 * <p>继承 {@link PageRequest} 复用 page/size 绑定、缺省值与 JSR-380 校验；
 * 过滤字段全部可空（null 时不过滤）。</p>
 */
@Schema(description = "商户分页查询请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantPageQueryDto extends PageRequest {

    @Schema(description = "商户名称，模糊匹配")
    private String name;

    @Schema(description = "商户状态（0-3），精确匹配")
    private Integer status;

    @Schema(description = "创建时间范围起（yyyy-MM-dd HH:mm:ss，含）")
    private String createdAtFrom;

    @Schema(description = "创建时间范围止（yyyy-MM-dd HH:mm:ss，含）")
    private String createdAtTo;
}
