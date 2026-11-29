package com.onepay.merchant.app.model;

/**
 * 编辑商户命令（app 层编排入参）：merchantNo 定位商户；
 * status 不可经此修改，编辑校验由领域行为 {@code MerchantDo.edit} 承载。
 */
public record MerchantUpdateCmd(
        Integer merchantNo,
        String name,
        String contact,
        String phone,
        String email,
        Integer feeRate,
        String remark) {
}
