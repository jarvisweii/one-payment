package com.onepay.merchant.api;

import com.onepay.merchant.api.dto.MerchantAuditDto;
import com.onepay.merchant.api.dto.MerchantCreateDto;
import com.onepay.merchant.api.dto.MerchantPageQueryDto;
import com.onepay.merchant.api.dto.MerchantPageRespDto;
import com.onepay.merchant.api.dto.MerchantRespDto;
import com.onepay.merchant.api.dto.MerchantUpdateDto;

/**
 * 商户对外服务契约（Dubbo 接口）：商户全生命周期（新增 / 编辑 / 审核 / 启停 / 查询）。
 * <p>由 pay-merchant-service 的 {@code adapter/rpc} 以 {@code @DubboService} 实现
 * （Dubbo 依赖与注册中心选型定案后接入）；消费方仅依赖本模块，不得依赖
 * pay-merchant-service。</p>
 * <p>契约演进只加不删；参数校验由服务侧承载，本模块仅承载传输结构。
 * 私钥内容不进本契约（仅经管理端 HTTP 下载端点获取），detail 返回的密钥摘要仅含公钥。</p>
 */
public interface MerchantApi {

    /**
     * 分页查询商户：name 模糊、status 精确、createdAt 区间闭，创建时间倒序。
     */
    MerchantPageRespDto page(MerchantPageQueryDto query);

    /**
     * 新增商户：status 置 0-待审核，merchantNo 由服务端生成。
     */
    MerchantRespDto create(MerchantCreateDto request);

    /**
     * 编辑基础信息（name / contact / phone / email / feeRate / remark）；status 不可经此修改。
     */
    MerchantRespDto update(MerchantUpdateDto request);

    /**
     * 审核：仅待审核状态可执行（重复审核抛 2002）。
     * 通过 → 启用并在同一事务内生成商户对 + 平台对两对密钥；拒绝 → 审核拒绝。
     */
    MerchantRespDto audit(MerchantAuditDto request);

    /**
     * 启用 / 禁用切换：仅启用↔禁用（待审核 / 审核拒绝抛 2002）。
     */
    MerchantRespDto toggleStatus(Long id);

    /**
     * 商户详情：含密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    MerchantRespDto detail(Long id);
}
