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
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商户管理端应用服务实现（app 层编排）：事务边界与 Cmd 解包，
 * 业务实现委托领域服务 {@link MerchantService}，出参为领域对象 Do，
 * 前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class MerchantAdminAppServiceImpl implements MerchantAdminAppService {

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
        return merchantService.create(cmd.name(), cmd.contact(), cmd.phone(),
                cmd.email(), cmd.feeRate(), cmd.remark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo update(MerchantUpdateCmd cmd) {
        return merchantService.update(cmd.merchantNo(), cmd.name(), cmd.contact(),
                cmd.phone(), cmd.email(), cmd.feeRate(), cmd.remark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo audit(MerchantAuditCmd cmd) {
        // 无登录体系，审核人暂取 "admin"；接入登录体系后改为当前操作人
        return merchantService.audit(cmd.merchantNo(), cmd.approved(), "admin");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo toggleStatus(Integer merchantNo) {
        return merchantService.toggleStatus(merchantNo);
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
