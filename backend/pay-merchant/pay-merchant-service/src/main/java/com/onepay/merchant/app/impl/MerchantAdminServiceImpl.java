package com.onepay.merchant.app.impl;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.common.page.Page;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.adapter.vo.MerchantKeyPairVo;
import com.onepay.merchant.adapter.vo.MerchantVo;
import com.onepay.merchant.app.MerchantAdminService;
import com.onepay.merchant.app.converter.MerchantVoConverter;
import com.onepay.merchant.domain.enums.MerchantErrorCode;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.MerchantPageQuery;
import com.onepay.merchant.domain.repository.MerchantRepository;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商户管理端服务实现（app 层编排）：事务、查重、单号/密钥生成、出参组装，不承载业务规则——
 * 校验与状态迁移全部委托领域聚合根 {@link MerchantDo} 的静态工厂与行为方法，
 * 持久化细节经领域仓储接口（infrastructure 实现）触达。
 * <p>RSA 密钥对生成以私有方法收敛在本类内（JDK KeyPairGenerator，RSA 2048，
 * 公钥 X.509 Base64、私钥 PKCS#8 Base64），不单设组件类。</p>
 */
@Service
@RequiredArgsConstructor
public class MerchantAdminServiceImpl implements MerchantAdminService {

    /**
     * app_id 前缀
     */
    private static final String APP_ID_PREFIX = "app_";

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String PART_PUBLIC = "public";
    private static final String PART_PRIVATE = "private";

    private final MerchantRepository merchantRepository;
    private final MerchantVoConverter dtoConverter;

    @Override
    public Page<MerchantVo> page(MerchantPageQueryDto request) {
        var query = new MerchantPageQuery(
                request.getName(),
                request.getStatus(),
                request.getCreatedAtFrom() == null ? null
                        : LocalDateTime.parse(request.getCreatedAtFrom(), FMT),
                request.getCreatedAtTo() == null ? null
                        : LocalDateTime.parse(request.getCreatedAtTo(), FMT));
        var result = merchantRepository.page(request.getPage(), request.getSize(), query);
        List<MerchantVo> list = result.records().stream()
                .map(dtoConverter::toVo)
                .toList();
        return Page.of(request.getPage(), request.getSize(), result.total(), list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantVo create(MerchantCreateReqDto request) {
        MerchantDo merchant = MerchantDo.create(generateMerchantNo(), generateAppId(),
                request.getName(), request.getContact(), request.getPhone(),
                request.getEmail(), request.getFeeRate(), request.getRemark());
        merchantRepository.save(merchant);
        return dtoConverter.toVo(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantVo update(Long id, MerchantUpdateReqDto request) {
        MerchantDo merchant = requireMerchant(id);
        merchant.edit(request.getName(), request.getContact(), request.getPhone(),
                request.getEmail(), request.getFeeRate(), request.getRemark());
        merchantRepository.update(merchant);
        return dtoConverter.toVo(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantVo audit(Long id, MerchantAuditReqDto request) {
        MerchantDo merchant = requireMerchant(id);
        LocalDateTime now = LocalDateTime.now();
        // 无登录体系，审核人暂取 "admin"；接入登录体系后改为当前操作人
        String auditBy = "admin";
        if (Boolean.TRUE.equals(request.getApproved())) {
            merchant.approve(auditBy, now);
            merchantRepository.update(merchant);
            // 商户对 + 平台对同事务落库：审核通过与密钥生成原子
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_MERCHANT);
            saveKeyPair(merchant.getMerchantNo(), MerchantKeyPairDo.TYPE_PLATFORM);
        } else {
            merchant.reject(auditBy, now);
            merchantRepository.update(merchant);
        }
        return dtoConverter.toVo(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantVo toggleStatus(Long id) {
        MerchantDo merchant = requireMerchant(id);
        merchant.toggleStatus();
        merchantRepository.update(merchant);
        return dtoConverter.toVo(merchant);
    }

    @Override
    public MerchantVo detail(Long id) {
        MerchantDo merchant = requireMerchant(id);
        MerchantVo resp = dtoConverter.toVo(merchant);
        List<MerchantKeyPairVo> keyPairs = merchantRepository.findKeyPairsByMerchantNo(merchant.getMerchantNo())
                .stream()
                .map(dtoConverter::toKeyPairVo)
                .toList();
        resp.setKeyPairs(keyPairs);
        return resp;
    }

    @Override
    public String keyContent(Long id, int type, String part) {
        if (type != MerchantKeyPairDo.TYPE_MERCHANT && type != MerchantKeyPairDo.TYPE_PLATFORM) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥类型非法: " + type);
        }
        boolean isPublic = PART_PUBLIC.equals(part);
        if (!isPublic && !PART_PRIVATE.equals(part)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "密钥部分非法: " + part);
        }
        // 密钥对按商户编号定位：先按主键取商户拿到 merchant_no，再查其密钥对
        MerchantDo merchant = requireMerchant(id);
        MerchantKeyPairDo keyPair = merchantRepository.findKeyPair(merchant.getMerchantNo(), type)
                .orElseThrow(() -> new BusinessException(MerchantErrorCode.MERCHANT_KEY_PAIR_MISSING));
        return isPublic ? keyPair.getPublicKey() : keyPair.getPrivateKey();
    }

    private MerchantDo requireMerchant(Long id) {
        return merchantRepository.findById(id)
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
     * app_id：app_ + 10位随机数字，撞库则重新生成。
     */
    private String generateAppId() {
        while (true) {
            String appId = APP_ID_PREFIX + String.format("%010d",
                    ThreadLocalRandom.current().nextLong(10_000_000_000L));
            if (!merchantRepository.existsByAppId(appId)) {
                return appId;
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
