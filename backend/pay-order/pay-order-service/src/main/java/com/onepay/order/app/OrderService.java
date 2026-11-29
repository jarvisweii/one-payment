package com.onepay.order.app;

import com.onepay.order.adapter.dto.OrderBatchCreateReqDto;
import com.onepay.order.adapter.dto.OrderCreateReqDto;
import com.onepay.order.adapter.vo.OrderBatchCreateVo;
import com.onepay.order.adapter.vo.OrderCreateVo;
import com.onepay.order.adapter.vo.OrderQueryVo;

/**
 * 订单服务。
 * <p>入参为 DTO，组装与校验在 app 层直接委托
 * 领域静态工厂（{@code OrderDo.create}）承载，
 * 出参为视图 Vo：创建类 OrderCreateVo + 查询类 OrderQueryVo（领域模型 → Vo 经 MapStructPlus，转换器在 adapter 层）。</p>
 */
public interface OrderService {

    /**
     * 创建订单：入参 DTO，组装与校验在 service 内经
     * 领域工厂组装；出参为 Vo 视图。
     * <p>商户订单号重复属业务冲突：抛 3003；平台单号撞唯一键属技术性冲突，
     * 不做换号重试，抛"订单号重复"系统异常。</p>
     */
    OrderCreateVo create(OrderCreateReqDto request);

    /**
     * 批量创建订单（原子语义）：单事务内逐单校验+落库，任一单校验失败
     * （金额非法/渠道非法/商户单号重复）则整批回滚抛 BusinessException，
     * 不存在部分成功——批量下单是同一发起方的一次性操作，部分成功会让调用方对账困难。
     * 平台单号撞唯一键属技术性冲突，仍走换号重试；商户单号重复属业务冲突，整批失败。
     */
    OrderBatchCreateVo createBatch(OrderBatchCreateReqDto request);

    OrderQueryVo findByOrderNo(String orderNo);
}
