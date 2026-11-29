package com.onepay.merchant.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 商户响应契约：新增 / 编辑 / 审核 / 启停 / 详情统一出参。
 * <p>keyPairs 仅详情口径返回，仅含公钥与是否有私钥标记，绝不含私钥；
 * statusDesc 由服务端按状态码派生。</p>
 */
@Data
public class MerchantRespDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户编号，平台生成，全局唯一
     */
    private Integer merchantNo;

    /**
     * 商户名称
     */
    private String name;

    /**
     * 联系人
     */
    private String contact;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 费率，万分比（60 = 0.6%）
     */
    private Integer feeRate;

    /**
     * 商户状态：0-待审核 1-启用 2-禁用 3-审核拒绝
     */
    private Integer status;

    /**
     * 商户状态描述
     */
    private String statusDesc;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 密钥对摘要（仅详情口径返回；仅公钥，绝无私钥）
     */
    private List<MerchantKeyPairDto> keyPairs;
}
