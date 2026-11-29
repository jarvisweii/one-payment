package com.onepay.order.adapter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单创建响应（当前仅订单域；代付/退款预留）。
 * <p>取消"orderType + 三个子对象（非本类型侧为 null）"的包装形态后，创建统一返回本扁平对象；
 * 2026-10-23 代付/退款删除后仅订单写入，PAYOUT(2)/REFUND(3) 作为未来扩展预留。</p>
 * <ul>
 *   <li>{@code orderType}：当前恒为 1-订单；</li>
 *   <li>{@code orderNo}：平台业务单号（P 前缀），即 t_order.order_no；</li>
 *   <li>{@code status}：订单域状态码 0-6（t_order.status 列）；</li>
 *   <li>{@code statusDesc}：域状态描述（如"待支付"）。</li>
 * </ul>
 * <p>响应 data 由订单 service 在创建成功后手工 builder 组装，
 * 不引入 MapStruct 映射——域状态码与描述直接取自充血领域对象的当前状态。</p>
 */
@Schema(description = "订单创建响应（当前仅订单域；代付/退款预留）")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateVo {

    /**
     * 订单类型：1-订单（2-代付 / 3-退款预留）
     */
    @Schema(description = "订单类型：1-订单（2-代付 / 3-退款预留）", example = "1")
    private Integer orderType;

    /**
     * 平台业务单号（P 前缀，总长 21；T/R 前缀预留）
     */
    @Schema(description = "平台业务单号（P 前缀，总长 21；T/R 预留）")
    private String orderNo;

    /**
     * 商户业务单号（与请求 outTradeNo 一致）
     */
    @Schema(description = "商户业务单号")
    private String outTradeNo;

    /**
     * 商户编号
     */
    @Schema(description = "商户编号")
    private Integer merchantNo;

    /**
     * 订单金额，单位分
     */
    @Schema(description = "订单金额，单位分")
    private Long amount;

    /**
     * 订单域状态码：0-6（OrderStatus）；代付/退款域预留
     */
    @Schema(description = "订单域状态码 0-6（代付/退款预留）")
    private Integer status;

    /**
     * 域状态描述
     */
    @Schema(description = "域状态描述")
    private String statusDesc;
}
