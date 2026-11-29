package com.onepay.user.app;

import com.onepay.user.app.model.CustomerUserCreateCmd;
import com.onepay.user.app.model.CustomerUserPageQuery;
import com.onepay.user.app.model.CustomerUserUpdateCmd;
import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.PageResult;

/**
 * 普通用户应用服务（app 层编排）：商户终端客户全生命周期（新增 / 编辑 / 启停 / 查询）。
 * 与管理端用户服务完全独立。
 * <p>入参为 Cmd / Query，出参为领域对象 Do，前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface CustomerUserAppService {

    /**
     * 分页查询普通用户：username/name 模糊、status/merchantNo 精确，创建时间倒序。
     */
    PageResult<CustomerUserDo> page(CustomerUserPageQuery query);

    /**
     * 新增普通用户：status=1 正常；user_no 平台生成（纯数字，撞库重试）。
     */
    CustomerUserDo create(CustomerUserCreateCmd cmd);

    /**
     * 编辑普通用户基础信息（name / phone / email / remark）；userNo / username / merchantNo 不可经此修改。
     */
    CustomerUserDo update(CustomerUserUpdateCmd cmd);

    /**
     * 正常 / 冻结切换（1↔0）。
     */
    CustomerUserDo toggleStatus(Integer userNo);
}
