package com.onepay.merchant.app.model;

/**
 * 商户变更流水审核命令（app 层编排入参）：requestNo 定位流水；
 * 审核状态迁移与生效编排由领域服务承载。
 */
public record MerchantChangeAuditCmd(
        String requestNo,
        boolean approved,
        String auditRemark) {
}
