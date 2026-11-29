package com.onepay.user.app;

import com.onepay.user.app.model.AdminUserCreateCmd;
import com.onepay.user.app.model.AdminUserPageQuery;
import com.onepay.user.app.model.AdminUserResetPasswordCmd;
import com.onepay.user.app.model.AdminUserUpdateCmd;
import com.onepay.user.domain.model.AdminUserDo;
import com.onepay.user.domain.repository.PageResult;

/**
 * 管理端用户应用服务（app 层编排）：登录本管理后台的操作人员全生命周期
 * （新增 / 编辑 / 启停 / 重置密码 / 查询）。与普通用户服务完全独立。
 * <p>入参为 Cmd / Query，出参为领域对象 Do，前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface AdminUserAppService {

    /**
     * 分页查询管理端用户：username/name 模糊、role/status 精确，创建时间倒序；不含密码哈希。
     */
    PageResult<AdminUserDo> page(AdminUserPageQuery query);

    /**
     * 新增管理端用户：status=1 启用；初始密码 BCrypt 哈希后存储；用户名重复 → 7001。
     */
    AdminUserDo create(AdminUserCreateCmd cmd);

    /**
     * 编辑管理端用户基础信息（name / email / phone）；username / role 创建后不可变，status 不可经此修改。
     */
    AdminUserDo update(AdminUserUpdateCmd cmd);

    /**
     * 启用 / 禁用切换（1↔0）；超级管理员（用户名 admin）不可禁用 → 7003。
     */
    AdminUserDo toggleStatus(String username);

    /**
     * 重置密码：新密码 BCrypt 哈希后存储。
     */
    void resetPassword(AdminUserResetPasswordCmd cmd);
}
