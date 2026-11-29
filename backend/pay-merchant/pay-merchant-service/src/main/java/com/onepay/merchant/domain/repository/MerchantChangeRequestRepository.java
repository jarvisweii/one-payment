package com.onepay.merchant.domain.repository;

import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import java.util.Optional;

/**
 * 商户变更流水仓储接口（领域层持有，infrastructure 提供实现）：
 * t_merchant_change_request 单表读写，出入参均为领域对象。
 */
public interface MerchantChangeRequestRepository {

    /**
     * 新增变更流水（实现负责把持久化主键回填到领域对象）。
     */
    void save(MerchantChangeRequestDo request);

    /**
     * 按主键更新变更流水（审核结果等）。
     */
    void update(MerchantChangeRequestDo request);

    /**
     * 按流水号查询。
     */
    Optional<MerchantChangeRequestDo> findByRequestNo(String requestNo);

    /**
     * 按主键查询。
     */
    Optional<MerchantChangeRequestDo> findById(Long id);

    /**
     * 商户是否存在待审核流水（同一商户同时只允许一条待审核，防止乱序生效）。
     */
    boolean existsPendingByMerchantNo(Integer merchantNo);

    /**
     * 分页查询变更流水：status 可空（null 时不过滤），创建时间倒序。
     */
    PageResult<MerchantChangeRequestDo> page(int page, int size, MerchantChangeStatus status);
}
