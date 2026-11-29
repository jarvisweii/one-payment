package com.onepay.order.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 订单实体，映射 t_order（分表口径：订单全部字段同表，status 为订单域状态码 0-6）。
 */
@Data
@TableName("t_order")
public class OrderPo {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 平台订单号，全局唯一（P 前缀）
     */
    private String orderNo;

    /**
     * 商户编号，关联 t_merchant.merchant_no
     */
    private Integer merchantNo;

    /**
     * 商户订单号（同商户内唯一）
     */
    private String outTradeNo;

    /**
     * 订单金额，单位分
     */
    private Long amount;

    /**
     * 币种，三位货币代码
     */
    private String currency;

    /**
     * 异步通知地址
     */
    private String notifyUrl;

    /**
     * 订单域状态：0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款
     */
    private Integer status;

    /**
     * 支付渠道：0-未知 1-微信支付 2-支付宝 3-银联
     */
    private Integer payChannel;

    /**
     * 支付方式：0-未知 1-JSAPI 2-NATIVE 3-H5 4-APP 5-付款码
     */
    private Integer payType;

    /**
     * 商品标题
     */
    private String subject;

    /**
     * 渠道交易单号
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
     * 累计退款金额，单位分
     */
    private Long refundAmount;

    /**
     * 订单失效时间
     */
    private LocalDateTime expireTime;

    /**
     * 支付成功时间
     */
    private LocalDateTime payTime;

    /**
     * 订单关闭时间
     */
    private LocalDateTime closeTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 删除时间，NULL 表示未删除。
     * 使用 @TableLogic 映射 DATETIME 软删列：value="null" 期望逻辑未删除条件生成 deleted_at IS NULL，
     * delval="NOW()" 期望删除时写入当前时间。
     */
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
