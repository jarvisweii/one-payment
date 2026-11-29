package com.onepay.merchant.api.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * 新增商户契约：status 由服务端置 0-待审核，merchantNo 由服务端生成。
 * <p>参数校验由服务侧承载；字段演进只加不删。</p>
 */
@Data
public class MerchantCreateDto implements Serializable {

    private static final long serialVersionUID = 1L;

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
