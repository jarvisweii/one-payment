package com.onepay.user.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.user.persistence.entity.UserEntity;
import java.util.Optional;

/**
 * 普通用户仓储接口：t_user 单表读写，
 * 封装查询细节，service 层仅依赖此接口。
 * <p>唯一键冲突（uk_user_no）以
 * {@link org.springframework.dao.DuplicateKeyException} 原样向上抛，由调用方决定重试或报错语义。</p>
 */
public interface CustomerUserRepository {

    /**
     * 新增普通用户（单表 insert，主键由 MyBatis-Plus 回填到实体）。
     */
    void save(UserEntity entity);

    /**
     * 按主键更新普通用户。
     */
    void update(UserEntity entity);

    /**
     * 按主键查询普通用户。
     */
    Optional<UserEntity> findById(Long id);

    /**
     * 按用户编号查询。
     */
    Optional<UserEntity> findByUserNo(Integer userNo);

    /**
     * 分页查询普通用户：按 {@link CustomerUserPageQuery} 携带的常用列过滤（全部可空，
     * username/name 模糊、status/merchantNo 精确），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    Page<UserEntity> page(long page, long size, CustomerUserPageQuery query);
}
