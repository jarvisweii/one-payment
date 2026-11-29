package com.onepay.merchant.app.impl;

import com.onepay.merchant.app.MerchantAdminAppService;
import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.PageResult;
import com.onepay.merchant.domain.service.MerchantService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商户管理端应用服务实现（app 层编排）：事务边界、Cmd → 领域对象组装、
 * 领域行为调度（edit / approve / reject / toggleStatus）与落库委托；
 * 领域服务入参一律为 MerchantDo。出参为领域对象 Do，前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class MerchantAdminAppServiceImpl implements MerchantAdminAppService {

    /**
     * 无登录体系，审核人暂取 "admin"；接入登录体系后改为当前操作人
     */
    private static final String DEFAULT_AUDIT_BY = "admin";

    private final MerchantService merchantService;

    @Override
    public PageResult<MerchantDo> page(MerchantPageQuery query) {
        return merchantService.page(query.page(), query.size(),
                new com.onepay.merchant.domain.repository.MerchantPageQuery(
                        query.name(), query.status(), query.createdAtFrom(), query.createdAtTo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo create(MerchantCreateCmd cmd) {
        // Cmd → Do：领域工厂承载全部创建校验与默认值；平台编号由领域服务登记时生成
        MerchantDo merchant = MerchantDo.create(cmd.name(), cmd.contact(), cmd.phone(),
                cmd.email(), cmd.feeRate(), cmd.remark());
        return merchantService.register(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo update(MerchantUpdateCmd cmd) {
        MerchantDo merchant = merchantService.requireByMerchantNo(cmd.merchantNo());
        merchant.edit(cmd.name(), cmd.contact(), cmd.phone(),
                cmd.email(), cmd.feeRate(), cmd.remark());
        return merchantService.update(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo audit(MerchantAuditCmd cmd) {
        MerchantDo merchant = merchantService.requireByMerchantNo(cmd.merchantNo());
        LocalDateTime now = LocalDateTime.now();
        if (cmd.approved()) {
            merchant.approve(DEFAULT_AUDIT_BY, now);
        } else {
            merchant.reject(DEFAULT_AUDIT_BY, now);
        }
        return merchantService.audit(merchant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo toggleStatus(Integer merchantNo) {
        MerchantDo merchant = merchantService.requireByMerchantNo(merchantNo);
        merchant.toggleStatus();
        return merchantService.toggleStatus(merchant);
    }

    @Override
    public MerchantDo detail(Integer merchantNo) {
        return merchantService.requireByMerchantNo(merchantNo);
    }

    @Override
    public List<MerchantKeyPairDo> keyPairs(Integer merchantNo) {
        return merchantService.keyPairs(merchantNo);
    }

    @Override
    public String keyContent(Integer merchantNo, int type, String part) {
        return merchantService.keyContent(merchantNo, type, part);
    }
}
