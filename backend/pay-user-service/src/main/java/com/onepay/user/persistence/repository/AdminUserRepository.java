package com.onepay.user.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.persistence.entity.AdminUserEntity;
import java.util.Optional;

/**
 * 管理端用户仓储接口：t_admin_user 单表读写，
 * 封装查询细节，service 层仅依赖此接口。
 * <p>唯一键冲突（uk_admin_username）以
 * {@link org.springframework.dao.DuplicateKeyException} 原样向上抛，由调用方决定重试或报错语义。</p>
 */
public interface AdminUserRepository {

    /**
     * 新增管理端用户（单表 insert，主键由 MyBatis-Plus 回填到实体）。
     */
    void save(AdminUserEntity entity);

    /**
     * 按主键更新管理端用户。
     */
    void update(AdminUserEntity entity);

    /**
     * 按主键查询管理端用户。
     */
    Optional<AdminUserEntity> findById(Long id);

    /**
     * 判断用户名是否已存在（唯一键预检）。
     */
    boolean existsByUsername(String username);

    /**
     * 分页查询管理端用户：按 {@link AdminUserPageQuery} 携带的常用列过滤（全部可空，
     * username/name 模糊、role/status 精确），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    Page<AdminUserEntity> page(long page, long size, AdminUserPageQuery query);
}
