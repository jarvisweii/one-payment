package com.onepay.order.adapter.dto;

import com.onepay.common.page.PageRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单分页查询请求。
 * <p>继承 {@link PageRequest} 复用 page/size 绑定、缺省值与 JSR-380 校验；
 * 过滤字段取 t_order 常用列，全部可空（null 时不过滤）。</p>
 */
@Schema(description = "订单分页查询请求")
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderPageQueryDto extends PageRequest {

    @Schema(description = "平台订单号，精确匹配")
    private String orderNo;

    @Schema(description = "商户编号，精确匹配")
    private Integer merchantNo;

    @Schema(description = "商户订单号，精确匹配")
    private String outTradeNo;

    @Schema(description = "订单状态（0-6），精确匹配")
    private Integer status;

    @Schema(description = "支付渠道，精确匹配")
    private Integer payChannel;

    @Schema(description = "支付方式，精确匹配")
    private Integer payType;

    @Schema(description = "商品标题，模糊匹配")
    private String subject;

    @Schema(description = "渠道流水号，精确匹配")
    private String channelOrderNo;

    @Schema(description = "创建时间范围起（yyyy-MM-dd HH:mm:ss，含）")
    private String createdAtFrom;

    @Schema(description = "创建时间范围止（yyyy-MM-dd HH:mm:ss，含）")
    private String createdAtTo;
}
