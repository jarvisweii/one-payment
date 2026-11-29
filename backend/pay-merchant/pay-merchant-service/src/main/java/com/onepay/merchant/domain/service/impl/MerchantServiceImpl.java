package com.onepay.merchant.domain.service.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.PageResult;
import com.onepay.common.util.OrderNoGenerator;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.enums.MerchantChangeType;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.enums.MerchantStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantChangeRequestRepository;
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
 * 商户领域服务实现：承载商户全部业务规则（变更内容校验、商户编号生成、
 * 变更流水审核与生效编排、密钥对生成）与读写编排。
 * <p>写流程：创建 / 更新先落 t_merchant_change_request（待审核），
 * 审核通过后再生效到 t_merchant。本类是 domain 层唯一的 Spring 豁免点。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private static final String DEFAULT_AUDIT_BY = "admin";

    private final MerchantRepository merchantRepository;
    private final MerchantChangeRequestRepository changeRequestRepository;

    // ==================== 变更流水：提交 ====================

    @Override
    public MerchantChangeRequestDo submitCreate(MerchantChangeRequestDo request) {
        validateChangeContent(request);
        request.setRequestNo(OrderNoGenerator.generate(OrderNoGenerator.PREFIX_MERCHANT_CHANGE));
        request.setChangeType(MerchantChangeType.CREATE);
        request.setStatus(MerchantChangeStatus.PENDING);
        normalizeChangeContent(request);
        changeRequestRepository.save(request);
        return request;
    }

    @Override
    public MerchantChangeRequestDo submitUpdate(MerchantChangeRequestDo request) {
        validateChangeContent(request);
        requireByMerchantNo(request.getMerchantNo());
        if (changeRequestRepository.existsPendingByMerchantNo(request.getMerchantNo())) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_PENDING_CHANGE_EXISTS);
        }
        request.setRequestNo(OrderNoGenerator.generate(OrderNoGenerator.PREFIX_MERCHANT_CHANGE));
        request.setChangeType(MerchantChangeType.UPDATE);
        request.setStatus(MerchantChangeStatus.PENDING);
        normalizeChangeContent(request);
        changeRequestRepository.save(request);
        return request;
    }

    // ==================== 变更流水：审核与生效 ====================

    @Override
    public MerchantChangeRequestDo auditChange(String requestNo, boolean approved,
                                               String auditBy, String auditRemark) {
        MerchantChangeRequestDo request = requireChangeRequest(requestNo);
        if (request.getStatus() != MerchantChangeStatus.PENDING) {
            throw new BusinessException(MerchantErrorCode.MERCHANT_CHANGE_STATUS_ERROR);
        }
        request.setAuditBy(auditBy == null ? DEFAULT_AUDIT_BY : auditBy);
        request.setAuditTime(LocalDateTime.now());
        request.setAuditRemark(auditRemark == null ? "" : auditRemark);
        if (approved) {
            applyChange(request);
            request.setStatus(MerchantChangeStatus.APPROVED);
        } else {
            request.setStatus(MerchantChangeStatus.REJECTED);
        }
        changeRequestRepository.update(request);
        return request;
    }

    /**
     * 审核通过后生效变更：创建 = 登记商户（生成编号 + 落库 + 密钥对）；
     * 更新 = 将变更内容应用到已存在商户。
     */
    private void applyChange(MerchantChangeRequestDo request) {
        if (request.getChangeType() == MerchantChangeType.CREATE) {
            MerchantDo merchant = toMerchantDo(request);
            merchant.setMerchantNo(generateMerchantNo());
            merchant.setStatus(MerchantStatus.ENABLED);
            merchantRepository.save(merchant);
            request.setMerchantNo(merchant.getMerchantNo());
            // 商户对 + 平台对同事务落库：创建生效与密钥生成原子
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
            return;
        }
        // 更新：将变更内容应用到已存在商户
        MerchantDo merchant = requireByMerchantNo(request.getMerchantNo());
        merchant.setName(request.getName());
        merchant.setContact(request.getContact());
        merchant.setPhone(request.getPhone());
        merchant.setEmail(request.getEmail());
        merchant.setFeeRate(request.getFeeRate());
        merchant.setRemark(request.getRemark());
        merchantRepository.update(merchant);
    }

    /**
     * 变更内容 → 商户领域对象（创建场景）。
     */
    private MerchantDo toMerchantDo(MerchantChangeRequestDo request) {
        MerchantDo merchant = new MerchantDo();
        merchant.setName(request.getName());
        merchant.setContact(request.getContact());
        merchant.setPhone(request.getPhone());
        merchant.setEmail(request.getEmail());
        merchant.setFeeRate(request.getFeeRate());
        merchant.setRemark(request.getRemark());
        return merchant;
    }

    // ==================== 变更流水：查询 ====================

    @Override
    public MerchantChangeRequestDo requireChangeRequest(String requestNo) {
        return changeRequestRepository.findByRequestNo(requestNo)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_CHANGE_REQUEST_NOT_FOUND));
    }

    @Override
    public PageResult<MerchantChangeRequestDo> changeRequests(int page, int size,
                                                              MerchantChangeStatus status) {
        return changeRequestRepository.page(page, size, status);
    }

    // ==================== 商户：启停 / 查询 / 密钥 ====================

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

    // ==================== 私有：校验 / 归一化 / 生成 ====================

    /**
     * 变更内容校验（创建 / 更新共用）：名称、联系人、电话必填，费率区间。
     */
    private void validateChangeContent(MerchantChangeRequestDo request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "商户名称不能为空");
        }
        if (request.getContact() == null || request.getContact().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系人不能为空");
        }
        if (request.getPhone() == null || request.getPhone().isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "联系电话不能为空");
        }
        if (request.getFeeRate() == null || request.getFeeRate() < 0
                || request.getFeeRate() > MerchantDo.MAX_FEE_RATE) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "费率必须在0-10000万分比之间");
        }
    }

    /**
     * 可空字段归一化：email / remark 缺省为空串。
     */
    private void normalizeChangeContent(MerchantChangeRequestDo request) {
        request.setEmail(request.getEmail() == null ? "" : request.getEmail());
        request.setRemark(request.getRemark() == null ? "" : request.getRemark());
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
