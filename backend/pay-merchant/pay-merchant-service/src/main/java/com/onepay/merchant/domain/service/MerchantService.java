package com.onepay.merchant.domain.service;

import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.PageResult;
import java.util.List;

/**
 * 商户领域服务契约：承载商户业务实现（单号生成、仓储编排、密钥对生成），
 * app 层经本服务操作商户聚合，不直接依赖仓储。
 */
public interface MerchantService {

    /**
     * 新增商户：生成商户号（撞库重试）→ 领域工厂校验 → 落库。
     */
    MerchantDo create(String name, String contact, String phone, String email,
                      Integer feeRate, String remark);

    /**
     * 编辑商户：定位 → 领域行为校验 → 同步落库。
     */
    MerchantDo update(Integer merchantNo, String name, String contact, String phone,
                      String email, Integer feeRate, String remark);

    /**
     * 审核：定位 → 领域行为状态迁移 → 落库；
     * 通过时在同一事务内生成商户对 + 平台对两对密钥。
     */
    MerchantDo audit(Integer merchantNo, boolean approved, String auditBy);

    /**
     * 启用 / 禁用切换。
     */
    MerchantDo toggleStatus(Integer merchantNo);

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
     * 分页查询商户（过滤 / 排序细节由仓储承载）。
     */
    PageResult<MerchantDo> page(int page, int size, MerchantPageQuery query);
}
