package com.onepay.user.app.model;

/**
 * 管理端用户分页查询（app 层读查询）：过滤字段全部可空。
 */
public record AdminUserPageQuery(
        int page,
        int size,
        String username,
        String name,
        Integer role,
        Integer status) {
}
