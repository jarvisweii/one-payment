package com.onepay.user.domain.repository;

import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.model.PageResult;
import java.util.Optional;

/**
 * 管理端用户仓储接口（领域层持有，infrastructure 提供实现）：t_admin_user 单表读写，
 * 出入参均为领域模型，持久化细节不泄漏。
 * <p>唯一键冲突（uk_admin_username）以 DuplicateKeyException 原样向上抛，
 * 由调用方决定重试或报错语义。</p>
 */
public interface AdminUserRepository {

    /**
     * 新增管理端用户（实现负责 insert 后把持久化主键回填到领域对象）。
     */
    void save(AdminUserDo user);

    /**
     * 按主键更新管理端用户（实现按 user.id 重建实体后同步域状态）。
     */
    void update(AdminUserDo user);

    /**
     * 判断用户名是否已存在（唯一键预检）。
     */
    boolean existsByUsername(String username);

    /**
     * 按用户名查询管理端用户（username 全局唯一，业务定位键）。
     */
    Optional<AdminUserDo> findByUsername(String username);

    /**
     * 分页查询管理端用户：按 {@link AdminUserPageQuery} 携带的常用列过滤（全部可空，
     * username/name 模糊、role/status 精确），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    PageResult<AdminUserDo> page(long page, long size, AdminUserPageQuery query);
}
