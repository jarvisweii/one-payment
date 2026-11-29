package com.onepay.merchant.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
import com.onepay.merchant.domain.repository.PageResult;
import com.onepay.merchant.domain.service.MerchantService;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 商户领域服务：承载商户业务实现（单号生成、仓储编排、密钥对生成），
 * app 层经本服务操作商户聚合，不直接依赖仓储。
 * <p>本类是 domain 层唯一的 Spring 豁免点（@Service 注册、注入领域仓储接口）；
 * 其余 domain 代码保持纯 Java。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private final MerchantRepository merchantRepository;

    /**
     * 新增商户：生成商户号（撞库重试）→ 领域工厂校验 → 落库。
     */
    public MerchantDo create(String name, String contact, String phone, String email,
                             Integer feeRate, String remark) {
        MerchantDo merchant = MerchantDo.create(generateMerchantNo(),
                name, contact, phone, email, feeRate, remark);
        merchantRepository.save(merchant);
        return merchant;
    }

    /**
     * 编辑商户：定位 → 领域行为校验 → 同步落库。
     */
    public MerchantDo update(Integer merchantNo, String name, String contact, String phone,
                             String email, Integer feeRate, String remark) {
        MerchantDo merchant = requireByMerchantNo(merchantNo);
        merchant.edit(name, contact, phone, email, feeRate, remark);
        merchantRepository.update(merchant);
        return merchant;
    }

    /**
     * 审核：定位 → 领域行为状态迁移 → 落库；
     * 通过时在同一事务内生成商户对 + 平台对两对密钥。
     */
    public MerchantDo audit(Integer merchantNo, boolean approved, String auditBy) {
        MerchantDo merchant = requireByMerchantNo(merchantNo);
        LocalDateTime now = LocalDateTime.now();
        if (approved) {
            merchant.approve(auditBy, now);
            merchantRepository.update(merchant);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
        } else {
            merchant.reject(auditBy, now);
            merchantRepository.update(merchant);
        }
        return merchant;
    }

    /**
     * 启用 / 禁用切换。
     */
    public MerchantDo toggleStatus(Integer merchantNo) {
        MerchantDo merchant = requireByMerchantNo(merchantNo);
        merchant.toggleStatus();
        merchantRepository.update(merchant);
        return merchant;
    }

    /**
     * 按商户编号加载商户（不存在抛 2001）。
     */
    public MerchantDo requireByMerchantNo(Integer merchantNo) {
        return merchantRepository.findByMerchantNo(merchantNo)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_NOT_FOUND));
    }

    /**
     * 商户密钥对摘要（最多两行：商户对 + 平台对）。
     */
    public List<MerchantKeyPairDo> keyPairs(Integer merchantNo) {
        return merchantRepository.findKeyPairsByMerchantNo(merchantNo);
    }

    /**
     * 密钥文件内容：类型 / 部分合法性校验后返回公钥或私钥文本。
     */
    public String keyContent(Integer merchantNo, int type, String part) {
        if (type != MerchantKeyPairDo.TYPE_MERCHANT && type != MerchantKeyPairDo.TYPE_PLATFORM) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥类型非法: " + type);
        }
        boolean isPublic = "public".equals(part);
        if (!isPublic && !"private".equals(part)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥部分非法: " + part);
        }
        MerchantDo merchant = requireByMerchantNo(merchantNo);
        MerchantKeyPairDo keyPair = merchantRepository
                .findKeyPair(merchant.getMerchantNo(), type)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING));
        return isPublic ? keyPair.getPublicKey() : keyPair.getPrivateKey();
    }

    /**
     * 分页查询商户（过滤 / 排序细节由仓储承载）。
     */
    public PageResult<MerchantDo> page(int page, int size, MerchantPageQuery query) {
        return merchantRepository.page(page, size, query);
    }

    /**
     * 商户编号：9 位数字随机数（1..999999999，int 安全），撞库则重新生成。
     */
    private Integer generateMerchantNo() {
        while (true) {
            int merchantNo = ThreadLocalRandom.current().nextInt(1_000_000_000);
            if (merchantRepository.findByMerchantNo(merchantNo).isEmpty()) {
                return merchantNo;
            }
        }
    }

    /**
     * 生成 RSA 2048 密钥对并落库（公钥 X.509 Base64、私钥 PKCS#8 Base64）。
     */
    private void saveKeyPair(Integer merchantNo, int type) {
        KeyPairGenerator generator;
        try {
            generator = KeyPairGenerator.getInstance("RSA");
        } catch (NoSuchAlgorithmException e) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "RSA算法不可用");
        }
        generator.initialize(2048, new SecureRandom());
        KeyPair keyPair = generator.generateKeyPair();
        MerchantKeyPairDo domain = MerchantKeyPairDo.create(merchantNo, type,
                Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()),
                Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()));
        merchantRepository.saveKeyPair(domain);
    }
}
