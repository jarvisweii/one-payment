package com.onepay.merchant.domain.service;

import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import java.util.List;

/**
 * 商户领域服务契约：承载商户业务实现（字段校验、编号生成、密钥对生成、变更流水审核与生效编排）。
 * <p>写流程：创建 / 更新先落变更流水（待审核），审核通过后再生效到 t_merchant；
 * 领域对象为数据载体，本服务负责校验、默认值、状态迁移与落库。</p>
 */
public interface MerchantService {

    /**
     * 提交创建申请：校验变更内容 → 生成流水号 → 落待审核流水（merchantNo 为空，审核通过时生成）。
     */
    MerchantChangeRequestDo submitCreate(MerchantChangeRequestDo request);

    /**
     * 提交更新申请：校验变更内容与商户存在性 → 禁止重复待审核 → 落待审核流水。
     */
    MerchantChangeRequestDo submitUpdate(MerchantChangeRequestDo request);

    /**
     * 审核变更流水：待审核校验（2005）→ 通过则生效（创建 = 登记商户并生成编号；更新 = 更新商户资料）
     * → 拒绝则仅落审核结果。密钥对在「创建通过」时同事务生成。
     */
    MerchantChangeRequestDo auditChange(String requestNo, boolean approved, String auditBy, String auditRemark);

    /**
     * 按流水号加载变更流水（不存在抛 2004）。
     */
    MerchantChangeRequestDo requireChangeRequest(String requestNo);

    /**
     * 分页查询变更流水（status 可空）。
     */
    PageResult<MerchantChangeRequestDo> changeRequests(int page, int size, MerchantChangeStatus status);

    /**
     * 启用 / 禁用切换（不走审核流，直接生效）。
     */
    MerchantDo toggleStatus(MerchantDo input);

    /**
     * 按商户编号加载商户（不存在抛 2001）。
     */
    MerchantDo requireByMerchantNo(Integer merchantNo);

    /**
     * 商户密钥对摘要（最多两行：商户对 + 平台对）。
     */
    List<MerchantKeyPairDo> keyPairs(Integer merchantNo);

    /**
     * 密钥文件内容：类型 / 部分合法性校验后返回公钥或私钥文本。
     */
    String keyContent(Integer merchantNo, int type, String part);

    /**
     * 分页查询商户（已生效数据）。
     */
    PageResult<MerchantDo> page(int page, int size, MerchantPageQuery query);
}
