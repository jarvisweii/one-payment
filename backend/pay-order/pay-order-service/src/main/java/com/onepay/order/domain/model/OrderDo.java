package com.onepay.order.domain.model;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.util.OrderNoGenerator;
import com.onepay.order.domain.enums.OrderErrorCode;
import com.onepay.order.domain.enums.OrderStatus;
import java.time.LocalDateTime;

/**
 * 订单聚合根（充血领域模型）。
 * <p>纯 Java：手写必要 getter、无 setter；所有创建校验由静态工厂 {@link #create} 承载，
 * 所有状态迁移由行为方法承载，外部只能通过行为改变订单状态。</p>
 */
public class OrderDo {

    /**
     * 单笔订单金额上限：一亿元（单位分）
     */
    public static final long MAX_AMOUNT = 100_000_000_00L;

    private Long id;
    private String orderNo;
    private Integer merchantNo;
    private String outTradeNo;
    private Integer payChannel;
    private Integer payType;
    private OrderStatus status;
    private Long amount;
    private Long refundAmount;
    private String currency;
    private String subject;
    private String notifyUrl;
    private String channelOrderNo;
    private String errCode;
    private String errMsg;
    private LocalDateTime expireTime;
    private LocalDateTime payTime;
    private LocalDateTime closeTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private OrderDo() {
    }

    /**
     * 创建待支付订单：承载全部创建校验与默认值。
     */
    public static OrderDo create(Integer merchantNo, String outTradeNo, Integer payChannel, Integer payType,
                               Long amount, String subject, String notifyUrl,
                               String currency, LocalDateTime expireTime) {
        if (merchantNo == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "merchantNo非法");
        }
        if (outTradeNo == null || outTradeNo.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "outTradeNo不能为空");
        }
        if (amount == null || amount <= 0) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "订单金额必须大于0");
        }
        if (amount > MAX_AMOUNT) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "订单金额超限，最大一亿元");
        }
        if (payChannel == null || payChannel < 1 || payChannel > 3) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_INVALID, "支付渠道非法");
        }
        if (payType == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "payType不能为空");
        }
        if (subject == null || subject.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "subject不能为空");
        }

        OrderDo order = new OrderDo();
        order.orderNo = OrderNoGenerator.generate();
        order.merchantNo = merchantNo;
        order.outTradeNo = outTradeNo;
        order.payChannel = payChannel;
        order.payType = payType;
        order.status = OrderStatus.WAIT_PAY;
        order.amount = amount;
        order.refundAmount = 0L;
        order.currency = (currency == null || currency.isBlank()) ? "CNY" : currency;
        order.subject = subject;
        order.notifyUrl = notifyUrl == null ? "" : notifyUrl;
        order.channelOrderNo = "";
        order.errCode = "";
        order.errMsg = "";
        order.expireTime = expireTime;
        return order;
    }

    /**
     * 重构工厂：仅供持久化层重建领域对象，绕过创建校验。
     * <p>不做创建校验、不生成单号，所有字段（含 null）原样赋值；
     * 状态由调用方经 {@link OrderStatus#fromCode(Integer)} 还原后传入。
     * createdAt/updatedAt 为读侧展示字段（响应视图需要），写侧由持久层维护。</p>
     */
    public static OrderDo restore(Long id, String orderNo, Integer merchantNo, String outTradeNo,
                                Integer payChannel, Integer payType, OrderStatus status,
                                Long amount, Long refundAmount, String currency, String subject,
                                String notifyUrl, String channelOrderNo,
                                String errCode, String errMsg, LocalDateTime expireTime,
                                LocalDateTime payTime, LocalDateTime closeTime,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
        OrderDo order = new OrderDo();
        order.id = id;
        order.orderNo = orderNo;
        order.merchantNo = merchantNo;
        order.outTradeNo = outTradeNo;
        order.payChannel = payChannel;
        order.payType = payType;
        order.status = status;
        order.amount = amount;
        order.refundAmount = refundAmount;
        order.currency = currency;
        order.subject = subject;
        order.notifyUrl = notifyUrl;
        order.channelOrderNo = channelOrderNo;
        order.errCode = errCode;
        order.errMsg = errMsg;
        order.expireTime = expireTime;
        order.payTime = payTime;
        order.closeTime = closeTime;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        return order;
    }

    /**
     * 仅供仓储实现回填持久化主键（insert 后 MyBatis-Plus 回填），业务代码不得调用。
     */
    public void assignId(Long id) {
        this.id = id;
    }

    public boolean isFinal() {
        return status != null && status.isFinal();
    }

    // ==================== getter（无 setter） ====================

    public Long getId() {
        return id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public Integer getMerchantNo() {
        return merchantNo;
    }

    public String getOutTradeNo() {
        return outTradeNo;
    }

    public Integer getPayChannel() {
        return payChannel;
    }

    public Integer getPayType() {
        return payType;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Long getAmount() {
        return amount;
    }

    public Long getRefundAmount() {
        return refundAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getSubject() {
        return subject;
    }

    public String getNotifyUrl() {
        return notifyUrl;
    }

    public String getChannelOrderNo() {
        return channelOrderNo;
    }

    public String getErrCode() {
        return errCode;
    }

    public String getErrMsg() {
        return errMsg;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public LocalDateTime getPayTime() {
        return payTime;
    }

    public LocalDateTime getCloseTime() {
        return closeTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
