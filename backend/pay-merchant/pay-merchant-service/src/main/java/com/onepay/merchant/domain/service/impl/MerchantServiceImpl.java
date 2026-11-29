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
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 商户领域服务实现：注入领域仓储接口，编排领域行为与落库。
 * <p>本类是 domain 层唯一的 Spring 豁免点（@Service 注册、注入领域仓储接口）；
 * 其余 domain 代码保持纯 Java。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private final MerchantRepository merchantRepository;

    @Override
    public MerchantDo register(MerchantDo merchant) {
        merchant.assignMerchantNo(generateMerchantNo());
        merchantRepository.save(merchant);
        return merchant;
    }

    @Override
    public MerchantDo update(MerchantDo merchant) {
        merchantRepository.update(merchant);
        return merchant;
    }

    @Override
    public MerchantDo audit(MerchantDo merchant) {
        merchantRepository.update(merchant);
        if (merchant.getStatus() == com.onepay.merchant.domain.enums.MerchantStatus.ENABLED) {
            // 商户对 + 平台对同事务落库：审核通过与密钥生成原子
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
        }
        return merchant;
    }

    @Override
    public MerchantDo toggleStatus(MerchantDo merchant) {
        merchantRepository.update(merchant);
        return merchant;
    }

    @Override
    public MerchantDo requireByMerchantNo(Integer merchantNo) {
        return merchantRepository.findByMerchantNo(merchantNo)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_NOT_FOUND));
    }

    @Override
    public List<MerchantKeyPairDo> keyPairs(Integer merchantNo) {
        return merchantRepository.findKeyPairsByMerchantNo(merchantNo);
    }

    @Override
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

    @Override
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
