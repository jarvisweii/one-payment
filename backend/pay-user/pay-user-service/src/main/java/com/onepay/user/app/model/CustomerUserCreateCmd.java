package com.onepay.user.app.model;

/**
 * 新增普通用户命令（app 层编排入参）：userNo 由 app 编排层生成，
 * 创建校验由领域工厂 {@code CustomerUserDo.create} 承载。
 */
public record CustomerUserCreateCmd(
        String username,
        String name,
        String phone,
        String email,
        Integer merchantNo,
        String remark) {
}
