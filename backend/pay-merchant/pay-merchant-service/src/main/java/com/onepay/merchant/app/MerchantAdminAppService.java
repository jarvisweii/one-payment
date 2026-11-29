package com.onepay.merchant.app;

import com.onepay.merchant.app.model.MerchantAuditCmd;
import com.onepay.merchant.app.model.MerchantCreateCmd;
import com.onepay.merchant.app.model.MerchantPageQuery;
import com.onepay.merchant.app.model.MerchantUpdateCmd;
import com.onepay.merchant.domain.model.MerchantDo;
import com.onepay.merchant.domain.model.MerchantKeyPairDo;
import com.onepay.merchant.domain.repository.PageResult;
import java.util.List;

/**
 * 商户管理端应用服务（app 层编排）：商户全生命周期（新增 / 编辑 / 审核 / 启停 / 查询）。
 * <p>应用服务统一命名 {@code XXXAdminAppService} / {@code XXXAdminAppServiceImpl}，位于 {@code app/}，
 * 与 adapter 层的 {@code XXXAdminController} 对应；入参为 Cmd / Query，出参为领域对象 Do，
 * 前端视图（Vo）由 adapter 层转换组装。</p>
 */
public interface MerchantAdminAppService {

    /**
     * 分页查询商户：name 模糊、status 精确、createdAt 区间闭，创建时间倒序。
     */
    PageResult<MerchantDo> page(MerchantPageQuery query);

    /**
     * 新增商户：status 置 0-待审核，merchantNo 由编排层生成。
     */
    MerchantDo create(MerchantCreateCmd cmd);

    /**
     * 编辑基础信息（name / contact / phone / email / feeRate / remark）；status 不可经此修改。
     */
    MerchantDo update(MerchantUpdateCmd cmd);

    /**
     * 审核：仅待审核状态可执行（重复审核 → 2002）。
     * 通过 → 启用并在同一事务内生成商户对 + 平台对两对密钥；拒绝 → 审核拒绝。
     */
    MerchantDo audit(MerchantAuditCmd cmd);

    /**
     * 启用 / 禁用切换：仅启用↔禁用（待审核 / 审核拒绝 → 2002）。
     */
    MerchantDo toggleStatus(Integer merchantNo);

    /**
     * 商户详情（不含密钥摘要，密钥对经 {@link #keyPairs} 查询后由 adapter 组装视图）。
     */
    MerchantDo detail(Integer merchantNo);

    /**
     * 商户密钥对摘要（仅公钥与是否有私钥标记，绝无私钥；最多两行：商户对 + 平台对）。
     */
    List<MerchantKeyPairDo> keyPairs(Integer merchantNo);

    /**
     * 密钥文件内容（下载端点出参）：按类型与 part 返回公钥 / 私钥文本。
     * 仅审核通过（密钥对已生成）后可用，密钥对缺失 → 2003。
     */
    String keyContent(Integer merchantNo, int type, String part);
}
