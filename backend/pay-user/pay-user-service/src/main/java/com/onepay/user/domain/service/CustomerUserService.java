package com.onepay.user.domain.service;

import com.onepay.user.domain.model.CustomerUserDo;
import com.onepay.user.domain.repository.CustomerUserPageQuery;
import com.onepay.user.domain.repository.PageResult;

/**
 * 普通用户领域服务契约：承载业务实现（userNo 生成与撞库重试、仓储编排），
 * app 层经本服务操作普通用户聚合，不直接依赖仓储。
 * <p>写操作入参一律为领域对象 {@link CustomerUserDo}（由 app 层组装或加载后传入）；
 * 读 / 定位方法以业务主键 userNo 查询。</p>
 */
public interface CustomerUserService {

    /**
     * 登记新普通用户：生成 userNo（撞库重试）回填到入参对象后落库。
     */
    CustomerUserDo register(CustomerUserDo customerUser);

    /**
     * 保存编辑结果（调用方已完成领域行为迁移）。
     */
    CustomerUserDo update(CustomerUserDo customerUser);

    /**
     * 保存启停切换结果（调用方已完成领域行为迁移）。
     */
    CustomerUserDo toggleStatus(CustomerUserDo customerUser);

    /**
     * 按用户编号加载普通用户（不存在抛 7101）。
     */
    CustomerUserDo requireByUserNo(Integer userNo);

    /**
     * 分页查询普通用户（过滤 / 排序细节由仓储承载）。
     */
    PageResult<CustomerUserDo> page(int page, int size, CustomerUserPageQuery query);
}
