package com.onepay.user.domain.service;

import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.PageResult;

/**
 * 普通用户领域服务契约：承载业务实现（userNo 生成与撞库重试、定位、仓储编排），
 * app 层经本服务操作普通用户聚合，不直接依赖仓储。
 */
public interface CustomerUserService {

    /**
     * 新增普通用户：生成 userNo（撞库重试）→ 领域工厂校验 → 落库。
     */
    CustomerUserDo create(String username, String name, String phone, String email,
                          Integer merchantNo, String remark);

    /**
     * 编辑普通用户：定位 → 领域行为校验 → 同步落库。
     */
    CustomerUserDo update(Integer userNo, String name, String phone, String email, String remark);

    /**
     * 正常 / 冻结切换。
     */
    CustomerUserDo toggleStatus(Integer userNo);

    /**
     * 按用户编号加载普通用户（不存在抛 7101）。
     */
    CustomerUserDo requireByUserNo(Integer userNo);

    /**
     * 分页查询普通用户（过滤 / 排序细节由仓储承载）。
     */
    PageResult<CustomerUserDo> page(int page, int size, CustomerUserPageQuery query);
}
