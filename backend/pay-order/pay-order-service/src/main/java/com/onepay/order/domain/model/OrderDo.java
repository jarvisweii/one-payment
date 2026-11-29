package com.onepay.order.domain.model;

import com.onepay.order.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订单领域对象（数据载体）：字段与业务列对应，状态使用领域枚举。
 * <p>业务规则（字段校验、默认值、单号生成、状态迁移）由领域服务 {@code OrderService} 承载，
 * 本类不再包含行为方法；层间转换统一由 MapStruct converter 完成。</p>
 */
@Data
public class OrderDo {

    /**
     * 单笔订单金额上限：一亿元（单位分）
     */
    public static final long MAX_AMOUNT = 100_000_000_00L;

    /**
     * 主键（持久化层回填，不对外暴露）
     */
    private Long id;

    /**
     * 平台订单号（P 前缀，领域服务创建时生成）
     */
    private String orderNo;

    /**
     * 商户编号
     */
    private Integer merchantNo;

    /**
     * 商户订单号
     */
    private String outTradeNo;

    /**
     * 支付渠道
     */
    private Integer payChannel;

    /**
     * 支付方式
     */
    private Integer payType;

    /**
     * 订单状态
     */
    private OrderStatus status;

    /**
     * 金额（分）
     */
    private Long amount;

    /**
     * 已退款金额（分）
     */
    private Long refundAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 商品标题
     */
    private String subject;

    /**
     * 异步通知地址
     */
    private String notifyUrl;

    /**
     * 渠道单号
     */
    private String channelOrderNo;

    /**
     * 渠道错误码
     */
    private String errCode;

    /**
     * 渠道错误信息
     */
    private String errMsg;

    /**
     * 订单过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 关闭时间
     */
    private LocalDateTime closeTime;

    /**
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime updatedAt;
}
