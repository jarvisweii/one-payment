package com.onepay.user.domain.repository;

import com.onepay.user.domain.model.CustomerUserDo;
import java.util.Optional;

/**
 * 普通用户仓储接口（领域层持有，infrastructure 提供实现）：t_user 单表读写，
 * 出入参均为领域模型，持久化细节不泄漏。
 * <p>唯一键冲突（uk_user_no）以 DuplicateKeyException 原样向上抛，
 * 由调用方决定重试或报错语义。</p>
 */
public interface CustomerUserRepository {

    /**
     * 新增普通用户（实现负责 insert 后把持久化主键回填到领域对象）。
     */
    void save(CustomerUserDo user);

    /**
     * 按主键更新普通用户（实现按 user.id 重建实体后同步域状态）。
     */
    void update(CustomerUserDo user);

    /**
     * 按主键查询普通用户。
     */
    Optional<CustomerUserDo> findById(Long id);

    /**
     * 按用户编号查询。
     */
    Optional<CustomerUserDo> findByUserNo(Integer userNo);

    /**
     * 分页查询普通用户：按 {@link CustomerUserPageQuery} 携带的常用列过滤（全部可空，
     * username/name 模糊、status/merchantNo 精确），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    PageResult<CustomerUserDo> page(long page, long size, CustomerUserPageQuery query);
}
