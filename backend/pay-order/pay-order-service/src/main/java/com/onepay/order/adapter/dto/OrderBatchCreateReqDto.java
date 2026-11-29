package com.onepay.order.adapter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量创建订单请求。
 * <p>批量语义定案（原子）：单事务内逐单校验+落库，任一单校验失败（金额非法/渠道非法/
 * 商户单号重复）则整批回滚抛 BusinessException——批量下单通常是同一发起方的一次性操作，
 * 部分成功会让调用方对账困难。单号撞唯一键重试只处理平台生成单号的冲突（技术性冲突），
 * 商户单号重复属于业务冲突，直接整批失败。</p>
 * <p><b>元素契约（2026-10-23 接口拆分定案）</b>：元素类型为具体 {@link OrderCreateReqDto}，
 * 端点本身即批量创建语义，<b>元素无需也不会携带订单类型字段</b>——元素 DTO 本类自带公共字段
 * （无基类继承），不含多态注解与订单类型字段。</p>
 */
@Schema(description = "批量创建订单请求")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderBatchCreateReqDto {

    /**
     * 订单列表，1-100 条；元素级联校验（JSR-380）
     */
    @NotEmpty(message = "订单列表不能为空")
    @Size(max = 100, message = "单批最多100条")
    @Valid
    @Schema(description = "订单列表")
    private List<OrderCreateReqDto> orders;

    /**
     * 批量组装领域对象已收敛到 app 层（逐元素委托 {@code OrderDo.create}），
     * 与单个创建完全同一口径（校验与默认值由领域工厂承载）；DTO 仅承载 HTTP 契约。
     */
}
