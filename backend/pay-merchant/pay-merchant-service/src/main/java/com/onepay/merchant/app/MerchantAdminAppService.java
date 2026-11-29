package com.onepay.merchant.app;

import com.onepay.common.page.PageResult;
import com.onepay.merchant.app.model.MerchantChangeAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.enums.MerchantChangeStatus;
import com.onepay.merchant.domain.model.MerchantChangeRequestDo;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import java.util.List;

/**
 * 商户管理端应用服务（app 层编排）：商户全生命周期。
 * <p>创建 / 更新走审核流：先落变更流水（待审核），审核通过后再生效到 t_merchant；
 * 入参为 Cmd / Query，出参为领域对象 Do，前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface MerchantAdminAppService {

    /**
     * 分页查询商户（已生效数据）。
     */
    PageResult<MerchantDo> page(MerchantPageQuery query);

    /**
     * 提交创建申请：落待审核变更流水（审核通过后登记商户并生成编号）。
     */
    MerchantChangeRequestDo create(MerchantCreateCmd cmd);

    /**
     * 提交更新申请：落待审核变更流水（审核通过后更新商户资料）。
     */
    MerchantChangeRequestDo update(MerchantUpdateCmd cmd);

    /**
     * 审核变更流水：通过则生效变更，拒绝则仅落审核结果。
     */
    MerchantChangeRequestDo auditChange(MerchantChangeAuditCmd cmd);

    /**
     * 分页查询变更流水（status 可空）。
     */
    PageResult<MerchantChangeRequestDo> changeRequests(int page, int size, MerchantChangeStatus status);

    /**
     * 商户变更流水详情。
     */
    MerchantChangeRequestDo changeRequestDetail(String requestNo);

    /**
     * 启用 / 禁用切换：仅启用↔禁用（不走审核流，直接生效）。
     */
    MerchantDo toggleStatus(Integer merchantNo);

    /**
     * 商户详情（不含密钥摘要，密钥对经 {@link #keyPairs} 查询后由 adapter 组装视图）。
     */
    MerchantDo detail(Integer merchantNo);

    /**
     * 商户密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    List<MerchantKeyPairDo> keyPairs(Integer merchantNo);

    /**
     * 密钥文件内容（下载端点出参）：按类型与 part 返回公钥 / 私钥文本。
     */
    String keyContent(Integer merchantNo, int type, String part);
}
