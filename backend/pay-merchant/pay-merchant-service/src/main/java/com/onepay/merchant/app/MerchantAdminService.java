package com.onepay.merchant.app;

import com.onepay.common.page.Page;
import com.onepay.merchant.adapter.dto.MerchantAuditReqDto;
import com.onepay.merchant.adapter.dto.MerchantCreateReqDto;
import com.onepay.merchant.adapter.dto.MerchantPageQueryDto;
import com.onepay.merchant.adapter.dto.MerchantUpdateReqDto;
import com.onepay.merchant.adapter.vo.MerchantVo;

/**
 * 商户管理端应用服务（app 层编排）：商户全生命周期（新增/编辑/审核/启停/查询）。
 * <p>管理端应用服务统一命名 {@code XXXAdminService}，位于 {@code app/}，
 * 与 adapter 层的 {@code XXXAdminController} 对应。</p>
 */
public interface MerchantAdminService {

    /**
     * 分页查询商户：t_merchant 单表过滤（name 模糊、status 精确、createdAt 区间闭），
     * 按 created_at 倒序；不含密钥摘要。
     */
    Page<MerchantVo> page(MerchantPageQueryDto request);

    /**
     * 新增商户：status=0 待审核；平台生成 merchant_no（9 位数字）。
     */
    MerchantVo create(MerchantCreateReqDto request);

    /**
     * 编辑商户基础信息（name/contact/phone/email/feeRate/remark）；status 不可经此修改。
     */
    MerchantVo update(Integer merchantNo, MerchantUpdateReqDto request);

    /**
     * 审核：仅待审核状态可执行（重复审核 → 2002）。
     * 通过 → 启用并在同一事务内生成商户 + 平台两对 RSA 密钥落库；拒绝 → 审核拒绝。
     */
    MerchantVo audit(Integer merchantNo, MerchantAuditReqDto request);

    /**
     * 启用/禁用切换：仅启用↔禁用（待审核/审核拒绝 → 2002）。
     */
    MerchantVo toggleStatus(Integer merchantNo);

    /**
     * 商户详情：含密钥对摘要（仅公钥与是否有私钥标记，绝无私钥）。
     */
    MerchantVo detail(Integer merchantNo);

    /**
     * 密钥文件内容（下载端点出参）：按类型与 part 返回公钥/私钥文本。
     * 仅审核通过（密钥对已生成）后可用，密钥对缺失 → 2003。
     */
    String keyContent(Integer merchantNo, int type, String part);
}
