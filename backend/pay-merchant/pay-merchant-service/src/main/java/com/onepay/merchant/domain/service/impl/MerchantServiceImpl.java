package com.onepay.merchant.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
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
 * 商户领域服务实现：承载商户全部业务规则（字段校验、默认值、状态迁移、编号与密钥生成），
 * 领域对象为数据载体（{@link MerchantDo}），本层负责读写编排。
 * <p>本类是 domain 层唯一的 Spring 豁免点（@Service 注册、注入领域仓储接口）；
 * 其余 domain 代码保持纯 Java。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private static final String DEFAULT_AUDIT_BY = "admin";

    private final MerchantRepository merchantRepository;

    @Override
    public MerchantDo register(MerchantDo merchant) {
        validateRequiredFields(merchant);
        merchant.setMerchantNo(generateMerchantNo());
        merchant.setStatus(MerchantStatus.WAIT_AUDIT);
        normalizeOptionalFields(merchant);
        merchantRepository.save(merchant);
        return merchant;
    }

    @Override
    public MerchantDo update(MerchantDo input) {
        MerchantDo merchant = requireByMerchantNo(input.getMerchantNo());
        validateRequiredFields(input);
        merchant.setName(input.getName());
        merchant.setContact(input.getContact());
        merchant.setPhone(input.getPhone());
        merchant.setEmail(input.getEmail() == null ? "" : input.getEmail());
        merchant.setFeeRate(input.getFeeRate());
        merchant.setRemark(input.getRemark() == null ? "" : input.getRemark());
        merchantRepository.update(merchant);
        return merchant;
    }

    @Override
    public MerchantDo audit(MerchantDo input) {
        MerchantDo merchant = requireByMerchantNo(input.getMerchantNo());
        MerchantStatus target = input.getStatus();
        if (target != MerchantStatus.ENABLED && target != MerchantStatus.REJECTED) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "审核结果非法: " + target);
        }
        if (!merchant.getStatus().canAudit()) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_STATUS_ERROR,
                    "当前状态不允许审核: " + merchant.getStatus().getDesc());
        }
        merchant.setStatus(target);
        merchant.setAuditTime(LocalDateTime.now());
        merchant.setAuditBy(input.getAuditBy() == null ? DEFAULT_AUDIT_BY : input.getAuditBy());
        merchantRepository.update(merchant);
        if (target == MerchantStatus.ENABLED) {
            // 商户对 + 平台对同事务落库：审核通过与密钥生成原子
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
        }
        return merchant;
    }

    @Override
    public MerchantDo toggleStatus(MerchantDo input) {
        MerchantDo merchant = requireByMerchantNo(input.getMerchantNo());
        if (!merchant.getStatus().canToggle()) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_STATUS_ERROR,
                    "当前状态不允许启用/禁用切换: " + merchant.getStatus().getDesc());
        }
        merchant.setStatus(merchant.getStatus() == MerchantStatus.ENABLED
                ? MerchantStatus.DISABLED : MerchantStatus.ENABLED);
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
     * 创建 / 编辑共用的必填校验（费率区间、名称、联系人、电话）。
     */
    private void validateRequiredFields(MerchantDo merchant) {
        if (merchant.getName() == null || merchant.getName().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "商户名称不能为空");
        }
        if (merchant.getContact() == null || merchant.getContact().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系人不能为空");
        }
        if (merchant.getPhone() == null || merchant.getPhone().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系电话不能为空");
        }
        if (merchant.getFeeRate() == null || merchant.getFeeRate() < 0
                || merchant.getFeeRate() > MerchantDo.MAX_FEE_RATE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "费率必须在0-10000万分比之间");
        }
    }

    /**
     * 可空字段归一化：email / remark 缺省为空串。
     */
    private void normalizeOptionalFields(MerchantDo merchant) {
        merchant.setEmail(merchant.getEmail() == null ? "" : merchant.getEmail());
        merchant.setRemark(merchant.getRemark() == null ? "" : merchant.getRemark());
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
        MerchantKeyPairDo domain = new MerchantKeyPairDo();
        domain.setMerchantNo(merchantNo);
        domain.setType(type);
        domain.setPublicKey(Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()));
        domain.setPrivateKey(Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()));
        merchantRepository.saveKeyPair(domain);
    }
}
