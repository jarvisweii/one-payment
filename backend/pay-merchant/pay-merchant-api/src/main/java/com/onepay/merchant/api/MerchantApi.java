package com.onepay.merchant.api;

import com.onepay.merchant.api.dto.MerchantChangeAuditDto;
import com.onepay.merchant.api.dto.MerchantChangePageQueryDto;
import com.onepay.merchant.api.dto.MerchantChangePageRespDto;
import com.onepay.merchant.api.dto.MerchantChangeRequestDto;
import com.onepay.merchant.api.dto.MerchantCreateDto;
import com.onepay.merchant.api.dto.MerchantPageQueryDto;
import com.onepay.merchant.api.dto.MerchantPageRespDto;
import com.onepay.merchant.api.dto.MerchantRespDto;
import com.onepay.merchant.api.dto.MerchantUpdateDto;

/**
 * 商户对外服务契约（Dubbo 接口）：商户全生命周期。
 * <p>创建 / 更新走审核流：先落变更流水（待审核），审核通过后再生效到 t_merchant；
 * 由 pay-merchant-service 的 {@code adapter/rpc} 以 {@code @DubboService} 实现。
 * 契约演进只加不删；私钥内容不进本契约。</p>
 */
public interface MerchantApi {

    /**
     * 分页查询商户（已生效数据）。
     */
    MerchantPageRespDto page(MerchantPageQueryDto query);

    /**
     * 提交创建申请：落待审核变更流水（审核通过后登记商户并生成编号）。
     */
    MerchantChangeRequestDto create(MerchantCreateDto request);

    /**
     * 提交更新申请：落待审核变更流水（审核通过后更新商户资料）。
     */
    MerchantChangeRequestDto update(MerchantUpdateDto request);

    /**
     * 审核变更流水：通过则生效变更，拒绝则仅落审核结果。
     */
    MerchantChangeRequestDto auditChange(MerchantChangeAuditDto request);

    /**
     * 分页查询变更流水。
     */
    MerchantChangePageRespDto changeRequests(MerchantChangePageQueryDto query);

    /**
     * 启用 / 禁用切换：仅启用↔禁用（不走审核流，直接生效）。
     */
    MerchantRespDto toggleStatus(Integer merchantNo);

    /**
     * 商户详情：含密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    MerchantRespDto detail(Integer merchantNo);
}
