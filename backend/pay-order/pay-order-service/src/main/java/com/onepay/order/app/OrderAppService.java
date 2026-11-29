package com.onepay.order.app;

import com.onepay.order.app.model.OrderCreateCmd;
import com.onepay.order.app.model.OrderPageQuery;
import com.onepay.order.domain.model.OrderDo;
import com.onepay.order.domain.repository.PageResult;
import java.util.List;

/**
 * 订单应用服务（app 层编排）：订单创建与查询。
 * <p>入参为 Cmd / Query，出参为领域对象 Do，前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface OrderAppService {

    /**
     * 创建订单：商户订单号重复属业务冲突（3003）；平台单号撞唯一键属技术性冲突，
     * 不做换号重试，抛"订单号重复"系统异常。
     */
    OrderDo create(OrderCreateCmd cmd);

    /**
     * 批量创建订单（原子语义）：单事务内逐单校验 + 落库，任一单校验失败则整批回滚；
     * 商户单号重复属业务冲突，整批失败；平台单号撞唯一键属技术性冲突，无重试。
     */
    List<OrderDo> createBatch(List<OrderCreateCmd> cmds);

    /**
     * 按平台订单号查询（查不到 3001）。
     */
    OrderDo findByOrderNo(String orderNo);

    /**
     * 分页查询订单：单表过滤（全部可空），创建时间倒序。
     */
    PageResult<OrderDo> page(OrderPageQuery query);
}
