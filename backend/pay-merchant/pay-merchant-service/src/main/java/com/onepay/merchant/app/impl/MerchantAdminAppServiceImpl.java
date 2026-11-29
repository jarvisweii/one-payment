package com.onepay.merchant.app.impl;

import com.onepay.common.page.PageResult;
import com.onepay.merchant.app.MerchantAdminAppService;
import com.onepay.merchant.app.converter.MerchantCmdConverter;
import com.onepay.merchant.app.model.MerchantChangeAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.service.MerchantService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商户管理端应用服务实现（app 层编排）：事务边界、Cmd → Do 转换（converter）、
 * 领域服务委托。创建 / 更新先落变更流水，审核通过后由领域服务生效；
 * 出参为领域对象 Do，前端视图由 adapter 层转换组装。
 */
@Service
@RequiredArgsConstructor
public class MerchantAdminAppServiceImpl implements MerchantAdminAppService {

    private final MerchantService merchantService;
    private final MerchantCmdConverter cmdConverter;

    @Override
    public PageResult<MerchantDo> page(MerchantPageQuery query) {
        return merchantService.page(query.page(), query.size(),
                new com.onepay.merchant.domain.repository.MerchantPageQuery(
                        query.name(), query.status(), query.createdAtFrom(), query.createdAtTo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantChangeRequestDo create(MerchantCreateCmd cmd) {
        return merchantService.submitCreate(cmdConverter.toChangeRequest(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantChangeRequestDo update(MerchantUpdateCmd cmd) {
        return merchantService.submitUpdate(cmdConverter.toChangeRequest(cmd));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantChangeRequestDo auditChange(MerchantChangeAuditCmd cmd) {
        // 无登录体系，审核人暂取 "admin"；接入登录体系后改为当前操作人
        return merchantService.auditChange(cmd.requestNo(), cmd.approved(), "admin", cmd.auditRemark());
    }

    @Override
    public PageResult<MerchantChangeRequestDo> changeRequests(int page, int size,
                                                              MerchantChangeStatus status) {
        return merchantService.changeRequests(page, size, status);
    }

    @Override
    public MerchantChangeRequestDo changeRequestDetail(String requestNo) {
        return merchantService.requireChangeRequest(requestNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MerchantDo toggleStatus(Integer merchantNo) {
        MerchantDo target = new MerchantDo();
        target.setMerchantNo(merchantNo);
        return merchantService.toggleStatus(target);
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
