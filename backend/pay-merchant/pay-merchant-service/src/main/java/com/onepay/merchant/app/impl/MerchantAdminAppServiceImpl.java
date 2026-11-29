package com.onepay.merchant.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.merchant.app.MerchantAdminAppService;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantRepository;
import com.onepay.merchant.domain.repository.PageResult;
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
import org.springframework.transaction.annotation.Transactional;

/**
 * 商户管理端应用服务实现（app 层编排）：事务、查重、单号 / 密钥生成，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link MerchantDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达；出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 * <p>RSA 密钥对生成以私有方法收敛在本类内（JDK KeyPairGenerator，RSA 2048，
 * 公钥 X.509 Base64、私钥 PKCS#8 Base64），不单设组件类。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantAdminAppServiceImpl implements MerchantAdminAppService {

    private final MerchantRepository merchantRepository;

    @Override
    public PageResult<MerchantDo> page(MerchantPageQuery query) {
        return merchantRepository.page(query.page(), query.size(),
                new com.onepay.merchant.domain.repository.MerchantPageQuery(
                        query.name(), query.status(), query.createdAtFrom(), query.createdAtTo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo create(MerchantCreateCmd cmd) {
        MerchantDo merchant = MerchantDo.create(generateMerchantNo(),
                cmd.name(), cmd.contact(), cmd.phone(),
                cmd.email(), cmd.feeRate(), cmd.remark());
        merchantRepository.save(merchant);
        return merchant;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo update(MerchantUpdateCmd cmd) {
        MerchantDo merchant = requireMerchant(cmd.merchantNo());
        merchant.edit(cmd.name(), cmd.contact(), cmd.phone(),
                cmd.email(), cmd.feeRate(), cmd.remark());
        merchantRepository.update(merchant);
        return merchant;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo audit(MerchantAuditCmd cmd) {
        MerchantDo merchant = requireMerchant(cmd.merchantNo());
        LocalDateTime now = LocalDateTime.now();
        // 无登录体系，审核人暂取 "admin"；接入登录体系后改为当前操作人
        String auditBy = "admin";
        if (cmd.approved()) {
            merchant.approve(auditBy, now);
            merchantRepository.update(merchant);
            // 商户对 + 平台对同事务落库：审核通过与密钥生成原子
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
        } else {
            merchant.reject(auditBy, now);
            merchantRepository.update(merchant);
        }
        return merchant;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo toggleStatus(Integer merchantNo) {
        MerchantDo merchant = requireMerchant(merchantNo);
        merchant.toggleStatus();
        merchantRepository.update(merchant);
        return merchant;
    }

    @Override
    public MerchantDo detail(Integer merchantNo) {
        return requireMerchant(merchantNo);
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
        MerchantDo merchant = requireMerchant(merchantNo);
        MerchantKeyPairDo keyPair = merchantRepository.findKeyPair(merchant.getMerchantNo(), type)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING));
        return isPublic ? keyPair.getPublicKey() : keyPair.getPrivateKey();
    }

    private MerchantDo requireMerchant(Integer merchantNo) {
        return merchantRepository.findByMerchantNo(merchantNo)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_NOT_FOUND));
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
