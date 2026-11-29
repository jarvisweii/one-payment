package com.onepay.merchant.app.model;

/**
 * 商户审核命令（app 层编排入参）：merchantNo 定位商户；
 * 审核状态迁移由领域行为 {@code MerchantDo.approve / reject} 承载。
 */
public record MerchantAuditCmd(
        Integer merchantNo,
        boolean approved,
        String remark) {
}
