package com.onepay.merchant.app.model;

/**
 * 新增商户命令（app 层编排入参）：merchantNo 由 app 编排层生成，
 * 创建校验由领域工厂 {@code MerchantDo.create} 承载。
 */
public record MerchantCreateCmd(
        String name,
        String contact,
        String phone,
        String email,
        Integer feeRate,
        String remark) {
}
