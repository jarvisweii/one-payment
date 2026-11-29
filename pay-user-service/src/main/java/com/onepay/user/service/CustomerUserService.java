package com.onepay.user.service;

import com.onepay.common.page.Page;
import com.onepay.user.dto.CustomerUserCreateReqDTO;
import com.onepay.user.dto.CustomerUserPageQueryReqDTO;
import com.onepay.user.dto.CustomerUserRespDTO;
import com.onepay.user.dto.CustomerUserUpdateReqDTO;

/**
 * 普通用户服务：商户终端客户全生命周期（新增/编辑/启停/查询）。与管理端用户服务完全独立。
 */
public interface CustomerUserService {

    /**
     * 分页查询普通用户：t_user 单表过滤（username/name 模糊、status/merchantNo 精确），
     * 按 created_at 倒序。
     */
    Page<CustomerUserRespDTO> page(CustomerUserPageQueryReqDTO request);

    /**
     * 新增普通用户：status=1 正常；user_no 平台生成（纯数字，撞库重试）。
     */
    CustomerUserRespDTO create(CustomerUserCreateReqDTO request);

    /**
     * 编辑普通用户基础信息（name/phone/email/remark）；userNo/username/merchantNo 不可经此修改。
     */
    CustomerUserRespDTO update(Long id, CustomerUserUpdateReqDTO request);

    /**
     * 正常/冻结切换（1↔0）。
     */
    CustomerUserRespDTO toggleStatus(Long id);
}
