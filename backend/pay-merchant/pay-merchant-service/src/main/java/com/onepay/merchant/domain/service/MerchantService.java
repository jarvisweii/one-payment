package com.onepay.merchant.domain.service;

import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.PageResult;
import java.util.List;

/**
 * 商户领域服务契约：承载商户业务实现（编号生成、密钥对生成、仓储编排），
 * app 层经本服务操作商户聚合，不直接依赖仓储。
 * <p>写操作入参一律为领域对象 {@link MerchantDo}（由 app 层组装或加载后传入）；
 * 读 / 定位方法以业务主键 merchantNo 查询。</p>
 */
public interface MerchantService {

    /**
     * 登记新商户：生成商户编号（撞库重试）回填到入参对象后落库。
     */
    MerchantDo register(MerchantDo merchant);

    /**
     * 保存商户当前状态（调用方已完成领域行为迁移）。
     */
    MerchantDo update(MerchantDo merchant);

    /**
     * 审核落库：保存入参当前状态；状态为启用时生成商户对 + 平台对各一对密钥。
     */
    MerchantDo audit(MerchantDo merchant);

    /**
     * 保存启停切换结果（调用方已完成领域行为迁移）。
     */
    MerchantDo toggleStatus(MerchantDo merchant);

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
