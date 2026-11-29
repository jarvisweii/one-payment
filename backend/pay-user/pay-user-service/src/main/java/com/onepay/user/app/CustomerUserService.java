package com.onepay.user.app;

import com.onepay.common.page.Page;
import com.onepay.user.adapter.dto.CustomerUserCreateReqDto;
import com.onepay.user.adapter.dto.CustomerUserPageQueryDto;
import com.onepay.user.adapter.dto.CustomerUserUpdateReqDto;
import com.onepay.user.adapter.vo.CustomerUserVo;

/**
 * 普通用户服务：商户终端客户全生命周期（新增/编辑/启停/查询）。与管理端用户服务完全独立。
 */
public interface CustomerUserService {

    /**
     * 分页查询普通用户：t_user 单表过滤（username/name 模糊、status/merchantNo 精确），
     * 按 created_at 倒序。
     */
    Page<CustomerUserVo> page(CustomerUserPageQueryDto request);

    /**
     * 新增普通用户：status=1 正常；user_no 平台生成（纯数字，撞库重试）。
     */
    CustomerUserVo create(CustomerUserCreateReqDto request);

    /**
     * 编辑普通用户基础信息（name/phone/email/remark）；userNo/username/merchantNo 不可经此修改。
     */
    CustomerUserVo update(Integer userNo, CustomerUserUpdateReqDto request);

    /**
     * 正常/冻结切换（1↔0）。
     */
    CustomerUserVo toggleStatus(Integer userNo);
}
