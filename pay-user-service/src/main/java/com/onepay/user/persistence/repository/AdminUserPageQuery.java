package com.onepay.user.persistence.repository;

/**
 * 管理端用户分页查询条件（仓储层查询契约）：t_admin_user 常用过滤列，
 * 全部可空（null 时不过滤）。service 负责把请求 DTO 映射到此对象。
 */
public record AdminUserPageQuery(
        String username,
        String name,
        Integer role,
        Integer status
) {
}
