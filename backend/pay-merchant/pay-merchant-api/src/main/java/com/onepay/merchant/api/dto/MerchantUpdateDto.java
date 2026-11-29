package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 编辑商户契约：name / contact / phone / email / feeRate / remark；
 * id 定位商户，status 不可经此修改。
 */
@Data
public class MerchantUpdateDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户编号，平台生成，全局唯一（定位商户）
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
     * 备注
     */
    private String remark;
}
