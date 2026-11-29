package com.onepay.user.domain.service;

import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.AdminUserPageQuery;
import com.onepay.user.domain.repository.PageResult;

/**
 * 管理端用户领域服务契约：承载业务实现（唯一键查重、仓储编排），
 * app 层经本服务操作管理端用户聚合，不直接依赖仓储。
 * <p>写操作入参一律为领域对象 {@link AdminUserDo}（由 app 层组装或加载后传入）；
 * 读 / 定位方法以业务主键 username 查询。密码哈希由 app 层完成后传入。</p>
 */
public interface AdminUserService {

    /**
     * 登记新管理端用户：用户名查重（7001）→ 落库。
     */
    AdminUserDo register(AdminUserDo adminUser);

    /**
     * 保存编辑结果（调用方已完成领域行为迁移）。
     */
    AdminUserDo update(AdminUserDo adminUser);

    /**
     * 保存启停切换结果（调用方已完成领域行为迁移）。
     */
    AdminUserDo toggleStatus(AdminUserDo adminUser);

    /**
     * 保存新密码哈希（调用方已完成领域行为迁移）。
     */
    void resetPassword(AdminUserDo adminUser);

    /**
     * 按用户名加载管理端用户（不存在抛 7002）。
     */
    AdminUserDo requireByUsername(String username);

    /**
     * 分页查询管理端用户（过滤 / 排序细节由仓储承载）。
     */
    PageResult<AdminUserDo> page(int page, int size, AdminUserPageQuery query);
}
