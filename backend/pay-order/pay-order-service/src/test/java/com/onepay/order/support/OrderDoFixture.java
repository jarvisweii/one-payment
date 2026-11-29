package com.onepay.order.support;

import com.onepay.common.util.OrderNoGenerator;
import com.onepay.order.domain.enums.OrderStatus;
import com.onepay.order.domain.model.OrderDo;
import java.time.LocalDateTime;

/**
 * 订单领域对象测试夹具：以原 restore / create 的入参顺序构造数据载体，
 * 便于测试在「领域对象改为数据载体」后保持既有构造语义（仅测试使用）。
 */
public final class OrderDoFixture {

    private OrderDoFixture() {
    }

    /**
     * 模拟持久化重建：全字段赋值（含 id / 审计时间）。
     */
    public static OrderDo restore(Long id, String orderNo, Integer merchantNo, String outTradeNo,
                                  Integer payChannel, Integer payType, OrderStatus status,
                                  Long amount, Long refundAmount, String currency, String subject,
                                  String notifyUrl, String channelOrderNo, String errCode, String errMsg,
                                  LocalDateTime expireTime, LocalDateTime payTime, LocalDateTime closeTime,
                                  LocalDateTime createdAt, LocalDateTime updatedAt) {
        OrderDo order = new OrderDo();
        order.setId(id);
        order.setOrderNo(orderNo);
        order.setMerchantNo(merchantNo);
        order.setOutTradeNo(outTradeNo);
        order.setPayChannel(payChannel);
        order.setPayType(payType);
        order.setStatus(status);
        order.setAmount(amount);
        order.setRefundAmount(refundAmount);
        order.setCurrency(currency);
        order.setSubject(subject);
        order.setNotifyUrl(notifyUrl);
        order.setChannelOrderNo(channelOrderNo);
        order.setErrCode(errCode);
        order.setErrMsg(errMsg);
        order.setExpireTime(expireTime);
        order.setPayTime(payTime);
        order.setCloseTime(closeTime);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(updatedAt);
        return order;
    }

    /**
     * 模拟创建入参（单号、状态与默认值由领域服务赋值，故此处不预置）。
     */
    public static OrderDo create(Integer merchantNo, String outTradeNo, Integer payChannel, Integer payType,
                                 Long amount, String subject, String notifyUrl,
                                 String currency, LocalDateTime expireTime) {
        OrderDo order = new OrderDo();
        order.setMerchantNo(merchantNo);
        order.setOutTradeNo(outTradeNo);
        order.setPayChannel(payChannel);
        order.setPayType(payType);
        order.setAmount(amount);
        order.setSubject(subject);
        order.setNotifyUrl(notifyUrl);
        order.setCurrency(currency);
        order.setExpireTime(expireTime);
        order.setOrderNo(OrderNoGenerator.generate());
        return order;
    }
}
