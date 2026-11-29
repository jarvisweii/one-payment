package com.onepay.order.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.order.persistence.entity.OrderEntity;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓储接口（分表口径 2026-10-23）：单表 t_order，读写均为单实体操作，
 * 封装查询细节，service 层仅依赖此接口。
 * <p>save 直接 insert 单行；唯一键冲突（uk_order_no / uk_merchant_out_trade）以
 * {@link org.springframework.dao.DuplicateKeyException} 原样向上抛，由调用方决定重试或报错语义。</p>
 */
public interface OrderRepository {

    /**
     * 新增订单（单表 insert，主键由 MyBatis-Plus 回填到实体）。
     */
    void save(OrderEntity entity);

    void save(List<OrderEntity> entities);

    /**
     * 按主键更新订单（支付状态推进使用）。
     */
    void update(OrderEntity entity);

    /**
     * 按平台订单号查询（P 前缀），软删条件由 {@code @TableLogic} 自动追加。
     */
    Optional<OrderEntity> findByOrderNo(String orderNo);

    /**
     * 按创建幂等键查询（merchant_no + out_trade_no）。
     */
    Optional<OrderEntity> findByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo);

    /**
     * 判断指定商户下是否存在相同商户单号的订单。
     */
    boolean existsByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo);

    List<String> existsAnyByMerchantNoAndOutTradeNos(Integer merchantNo, List<String> outTradeNos);

    /**
     * 分页查询订单：同表按 {@link OrderPageQuery} 携带的常用列过滤（全部可空，
     * orderNo/outTradeNo/channelOrderNo 精确、subject 模糊、createdAt 区间闭），
     * 创建时间倒序。软删条件由 {@code @TableLogic} 自动追加。
     */
    Page<OrderEntity> page(long page, long size, OrderPageQuery query);
}
