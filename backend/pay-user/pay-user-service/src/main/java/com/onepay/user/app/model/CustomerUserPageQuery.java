package com.onepay.user.app.model;

/**
 * 普通用户分页查询（app 层读查询）：过滤字段全部可空。
 */
public record CustomerUserPageQuery(
        int page,
        int size,
        String username,
        String name,
        Integer status,
        Integer merchantNo) {
}
