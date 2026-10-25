package com.onepay.order.service;

import com.onepay.common.page.Page;
import com.onepay.order.dto.OrderBatchCreateReqDTO;
import com.onepay.order.dto.OrderBatchCreateRespDTO;
import com.onepay.order.dto.OrderCreateReqDTO;
import com.onepay.order.dto.OrderCreateRespDTO;
import com.onepay.order.dto.OrderPageQueryReqDTO;
import com.onepay.order.dto.OrderQueryRespDTO;

/**
 * 订单服务。
 * <p>MVC 口径：入参为 DTO，组装与校验在 service 内经
 * {@code dtoConverter.toDomain} 委托领域工厂（{@code Order.create}）承载，
 * 出参为视图 DTO：创建类 RespDTO + 查询类 QueryRespDTO（entity → DTO 经 MapStruct）。</p>
 */
public interface OrderService {

    /**
     * 创建订单：入参 DTO，组装与校验在 service 内经
     * dtoConverter.toDomain 委托领域工厂；出参为 RespDTO 视图。
     * <p>商户订单号重复属业务冲突：抛 3003；平台单号撞唯一键属技术性冲突，
     * 不做换号重试，抛"订单号重复"系统异常。</p>
     */
    OrderCreateRespDTO create(OrderCreateReqDTO request);

    /**
     * 批量创建订单（原子语义）：单事务内逐单校验+落库，任一单校验失败
     * （金额非法/渠道非法/商户单号重复）则整批回滚抛 BusinessException，
     * 不存在部分成功——批量下单是同一发起方的一次性操作，部分成功会让调用方对账困难。
     * 平台单号撞唯一键属技术性冲突，仍走换号重试；商户单号重复属业务冲突，整批失败。
     */
    OrderBatchCreateRespDTO createBatch(OrderBatchCreateReqDTO request);

    OrderQueryRespDTO findByOrderNo(String orderNo);

    /**
     * 分页查询订单（分表口径：只查 t_order，结构上不可能混入代付/退款）。
     * <p>入参 {@link OrderPageQueryReqDTO}：page/size 继承自 PageRequest，
     * 过滤字段为 t_order 常用列、全部可空；按 created_at 倒序。</p>
     */
    Page<OrderQueryRespDTO> page(OrderPageQueryReqDTO request);
}
