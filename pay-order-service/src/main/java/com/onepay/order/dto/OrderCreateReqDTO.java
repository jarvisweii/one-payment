package com.onepay.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.onepay.order.service.domain.Order;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 创建订单请求（POST /api/v1/orders 与批量端点入参元素）。
 * <p>本类自带公共字段（merchantId/outTradeNo/amount/notifyUrl），不继承任何基类；
 * 类型由端点本身确定，请求体不含订单类型字段，走普通 POJO 反序列化。</p>
 */
@Schema(description = "创建订单请求")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateReqDTO {

    /**
     * 商户ID
     */
    @NotNull(message = "不能为空")
    @Positive(message = "必须大于0")
    @Schema(description = "商户ID")
    private Long merchantId;

    /**
     * 商户订单号（商户侧业务单号，幂等键组成部分）
     */
    @NotBlank(message = "不能为空")
    @Size(max = 50, message = "长度不能超过64")
    @Schema(description = "商户订单号（商户侧业务单号）")
    private String outTradeNo;

    /**
     * 订单金额，单位分
     */
    @NotNull(message = "不能为空")
    @Positive(message = "必须大于0")
    @Schema(description = "订单金额，单位分")
    private Long amount;

    /**
     * 支付结果异步通知地址，可空
     */
    @Size(max = 256, message = "长度不能超过256")
    @Schema(description = "支付结果异步通知地址，可空")
    private String notifyUrl;

    /**
     * 支付渠道：1-微信支付 2-支付宝 3-银联
     */
    @NotNull(message = "不能为空")
    @Schema(description = "支付渠道：1-微信支付 2-支付宝 3-银联")
    private Integer payChannel;

    /**
     * 支付方式
     */
    @NotNull(message = "不能为空")
    @Schema(description = "支付方式")
    private Integer payType;

    /**
     * 商品标题
     */
    @NotBlank(message = "不能为空")
    @Size(max = 128, message = "长度不能超过128")
    @Schema(description = "商品标题")
    private String subject;

    /**
     * 币种，可空默认 CNY
     */
    @Size(max = 8, message = "长度不能超过8")
    @Schema(description = "币种，可空默认 CNY")
    private String currency;

    /**
     * 订单失效时间
     */
    @Schema(description = "订单失效时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;

    /**
     * 组装领域对象：委托 Order.create 承载校验与默认值。
     * <p>输入侧组装属于 DTO 职责，不走 MapStruct——充血模型构造私有，转换器无法直接构造。</p>
     */
    public Order toDomain() {
        return Order.create(getMerchantId(), getOutTradeNo(), payChannel, payType,
                getAmount(), subject, getNotifyUrl(), currency, expireTime);
    }
}
