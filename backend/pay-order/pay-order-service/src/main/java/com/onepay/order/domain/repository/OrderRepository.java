package com.onepay.order.domain.repository;

import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.model.PageResult;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓储接口（领域层持有，infrastructure 提供实现；分表口径 2026-10-23）：
 * 单表 t_order，读写均为单实体操作，出入参均为领域模型，持久化细节不泄漏。
 * <p>save 直接 insert 单行；唯一键冲突（uk_order_no / uk_merchant_out_trade）以
 * DuplicateKeyException 原样向上抛，由调用方决定重试或报错语义。</p>
 */
public interface OrderRepository {

    /**
     * 新增订单（单表 insert，实现负责把持久化主键回填到领域对象）。
     */
    void save(OrderDo order);

    /**
     * 批量新增订单：实现内逐单 insert（主键逐单回填），调用方以事务保证原子性。
     */
    void save(List<OrderDo> orders);

    /**
     * 按主键更新订单（支付状态推进使用）。
     */
    void update(OrderDo order);

    /**
     * 按平台订单号查询（P 前缀），软删条件由 {@code @TableLogic} 自动追加。
     */
    Optional<OrderDo> findByOrderNo(String orderNo);

    /**
     * 按创建幂等键查询（merchant_no + out_trade_no）。
     */
    Optional<OrderDo> findByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo);

    /**
     * 判断指定商户下是否存在相同商户单号的订单。
     */
    boolean existsByMerchantNoAndOutTradeNo(Integer merchantNo, String outTradeNo);

    /**
     * 批量查重：返回该商户下已存在的 out_trade_no 列表（批量创建预检）。
     */
    List<String> existsAnyByMerchantNoAndOutTradeNos(Integer merchantNo, List<String> outTradeNos);

    /**
     * 分页查询订单：同表按 {@link OrderPageQuery} 携带的常用列过滤（全部可空，
     * orderNo/outTradeNo/channelOrderNo 精确、subject 模糊、createdAt 区间闭），
     * 创建时间倒序。软删条件由 {@code @TableLogic} 自动追加。
     */
    PageResult<OrderDo> page(long page, long size, OrderPageQuery query);
}
