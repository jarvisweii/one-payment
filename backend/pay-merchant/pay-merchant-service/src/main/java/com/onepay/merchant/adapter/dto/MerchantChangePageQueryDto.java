package com.onepay.merchant.adapter.dto;

import com.onepay.common.page.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户变更流水分页查询请求。
 * <p>继承 {@link PageRequest} 复用 page/size 绑定、缺省值与 JSR-380 校验；
 * status 可空（null 时不过滤）。</p>
 */
@Schema(description = "商户变更流水分页查询请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantChangePageQueryDto extends PageRequest {

    @Schema(description = "审核状态（0-待审核 1-已通过 2-已拒绝），精确匹配")
    private Integer status;
}
