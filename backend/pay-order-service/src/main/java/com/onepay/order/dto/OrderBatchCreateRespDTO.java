package com.onepay.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量创建订单响应。
 * <p>原子语义：全部成功时 orders 含全部新建订单（含平台单号），successCount 等于 orders 大小；
 * 任一单失败则整批回滚抛 BusinessException，不会有部分成功响应。</p>
 */
@Schema(description = "批量创建订单响应")
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderBatchCreateRespDTO {

    /**
     * 成功创建的订单列表（含平台业务单号）
     */
    @Schema(description = "成功创建的订单列表")
    private List<OrderCreateRespDTO> orders;

    /**
     * 成功创建数量
     */
    @Schema(description = "成功创建数量")
    private int successCount;
}
