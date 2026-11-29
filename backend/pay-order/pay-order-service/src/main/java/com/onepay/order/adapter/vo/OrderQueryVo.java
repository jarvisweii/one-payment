package com.onepay.order.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单查询响应。
 */
@Schema(description = "订单查询响应")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderQueryVo {

    /**
     * 平台业务单号
     */
    @Schema(description = "平台业务单号")
    private String orderNo;

    /**
     * 商户业务单号
     */
    @Schema(description = "商户业务单号")
    private String outTradeNo;

    /**
     * 商户编号
     */
    @Schema(description = "商户编号")
    private Integer merchantNo;

    /**
     * 支付渠道
     */
    @Schema(description = "支付渠道")
    private Integer payChannel;

    /**
     * 支付方式
     */
    @Schema(description = "支付方式")
    private Integer payType;

    /**
     * 订单状态
     */
    @Schema(description = "订单状态")
    private Integer status;

    /**
     * 订单状态描述
     */
    @Schema(description = "订单状态描述")
    private String statusDesc;

    /**
     * 金额（分）
     */
    @Schema(description = "金额（分）")
    private Long amount;

    /**
     * 已退款金额（分）
     */
    @Schema(description = "已退款金额（分）")
    private Long refundAmount;

    /**
     * 币种
     */
    @Schema(description = "币种")
    private String currency;

    /**
     * 商品标题
     */
    @Schema(description = "商品标题")
    private String subject;

    /**
     * 异步通知地址
     */
    @Schema(description = "异步通知地址")
    private String notifyUrl;

    /**
     * 渠道单号
     */
    @Schema(description = "渠道单号")
    private String channelOrderNo;

    /**
     * 渠道错误码
     */
    @Schema(description = "渠道错误码")
    private String errCode;

    /**
     * 渠道错误信息
     */
    @Schema(description = "渠道错误信息")
    private String errMsg;

    /**
     * 订单过期时间
     */
    @Schema(description = "订单过期时间")
    private LocalDateTime expireTime;

    /**
     * 支付时间
     */
    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    /**
     * 关闭时间
     */
    @Schema(description = "关闭时间")
    private LocalDateTime closeTime;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
