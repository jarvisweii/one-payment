package com.onepay.merchant.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.onepay.merchant.persistence.entity.MerchantEntity;
import com.onepay.merchant.persistence.entity.MerchantKeyPairEntity;
import java.util.List;
import java.util.Optional;

/**
 * 商户仓储接口：t_merchant 与 t_merchant_key_pair 单表读写，
 * 封装查询细节，service 层仅依赖此接口。
 * <p>唯一键冲突（uk_merchant_no / uk_app_id）以
 * {@link org.springframework.dao.DuplicateKeyException} 原样向上抛，由调用方决定重试或报错语义。</p>
 */
public interface MerchantRepository {

    /**
     * 新增商户（单表 insert，主键由 MyBatis-Plus 回填到实体）。
     */
    void save(MerchantEntity entity);

    /**
     * 按主键更新商户。
     */
    void update(MerchantEntity entity);

    /**
     * 按主键查询商户。
     */
    Optional<MerchantEntity> findById(Long id);

    /**
     * 按商户编号查询。
     */
    Optional<MerchantEntity> findByMerchantNo(Integer merchantNo);

    /**
     * 判断 app_id 是否已存在（唯一键预检）。
     */
    boolean existsByAppId(String appId);

    /**
     * 分页查询商户：按 {@link MerchantPageQuery} 携带的常用列过滤（全部可空，
     * name 模糊、status 精确、createdAt 区间闭），创建时间倒序。
     * 软删条件由 {@code @TableLogic} 自动追加。
     */
    Page<MerchantEntity> page(long page, long size, MerchantPageQuery query);

    // ==================== 密钥对 ====================

    /**
     * 新增密钥对。
     */
    void saveKeyPair(MerchantKeyPairEntity entity);

    /**
     * 按商户编号查询其全部密钥对（最多两行：商户对 + 平台对）。
     */
    List<MerchantKeyPairEntity> findKeyPairsByMerchantNo(Integer merchantNo);

    /**
     * 按商户编号 + 类型查询密钥对（唯一）。
     */
    Optional<MerchantKeyPairEntity> findKeyPair(Integer merchantNo, int type);
}
