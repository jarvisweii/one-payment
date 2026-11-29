package com.onepay.merchant.domain.repository;

import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import java.util.List;
import java.util.Optional;

/**
 * 商户仓储接口（领域层持有，infrastructure 提供实现）：t_merchant 与 t_merchant_key_pair
 * 单表读写；出入参均为领域模型，持久化细节不泄漏。
 * <p>唯一键冲突（uk_merchant_no / uk_app_id）以 DuplicateKeyException 原样向上抛，
 * 由调用方决定重试或报错语义。</p>
 */
public interface MerchantRepository {

    /**
     * 新增商户（实现负责 insert 后把持久化主键回填到领域对象）。
     */
    void save(MerchantDo merchant);

    /**
     * 按主键更新商户（实现按 merchant.id 重建实体后同步域状态）。
     */
    void update(MerchantDo merchant);

    /**
     * 按主键查询商户。
     */
    Optional<MerchantDo> findById(Long id);

    /**
     * 按商户编号查询。
     */
    Optional<MerchantDo> findByMerchantNo(Integer merchantNo);

    /**
     * 判断 app_id 是否已存在（唯一键预检）。
     */
    boolean existsByAppId(String appId);

    /**
     * 分页查询商户：按 {@link MerchantPageQuery} 携带的常用列过滤（全部可空，
     * name 模糊、status 精确、createdAt 区间闭），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    PageResult<MerchantDo> page(long page, long size, MerchantPageQuery query);

    // ==================== 密钥对 ====================

    /**
     * 新增密钥对。
     */
    void saveKeyPair(MerchantKeyPairDo keyPair);

    /**
     * 按商户编号查询其全部密钥对（最多两行：商户对 + 平台对）。
     */
    List<MerchantKeyPairDo> findKeyPairsByMerchantNo(Integer merchantNo);

    /**
     * 按商户编号 + 类型查询密钥对（唯一）。
     */
    Optional<MerchantKeyPairDo> findKeyPair(Integer merchantNo, int type);
}
