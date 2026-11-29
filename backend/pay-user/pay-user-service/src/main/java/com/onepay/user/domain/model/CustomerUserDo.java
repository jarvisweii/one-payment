package com.onepay.user.domain.model;

import com.onepay.common.exception.BusinessException;
import com.onepay.common.exception.CommonErrorCode;
import com.onepay.user.domain.enums.CustomerUserStatus;
import java.time.LocalDateTime;

/**
 * 普通用户聚合根（充血领域模型）：商户的终端客户。
 * <p>纯 Java：手写必要 getter、无 setter；创建校验由静态工厂 {@link #create} 承载，
 * 状态迁移由行为方法承载。与管理端用户（{@link AdminUserDo}）完全独立，互不混用。</p>
 * <p>用户编号 user_no 为平台生成的纯数字编号（语义同 t_merchant.merchant_no）；
 * v1 无密码列，普通用户登录后续迭代。</p>
 */
public class CustomerUserDo {

    private Long id;
    private Integer userNo;
    private String username;
    private String name;
    private String phone;
    private String email;
    private CustomerUserStatus status;
    private Integer merchantNo;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private CustomerUserDo() {
    }

    /**
     * 创建普通用户（草稿）：承载全部创建校验与默认值；userNo 由领域服务登记时生成回填。
     */
    public static CustomerUserDo create(String username, String name,
                                      String phone, String email, Integer merchantNo, String remark) {
        if (username == null || username.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户名不能为空");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
        if (merchantNo == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "所属商户编号不能为空");
        }
        CustomerUserDo user = new CustomerUserDo();
        user.username = username;
        user.name = name;
        user.phone = phone == null ? "" : phone;
        user.email = email == null ? "" : email;
        user.status = CustomerUserStatus.NORMAL;
        user.merchantNo = merchantNo;
        user.remark = remark == null ? "" : remark;
        return user;
    }

    /**
     * 编辑基础信息：name/phone/email/remark；userNo/username/merchantNo 不可经此修改。
     */
    public void edit(String name, String phone, String email, String remark) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "姓名不能为空");
        }
        this.name = name;
        this.phone = phone == null ? "" : phone;
        this.email = email == null ? "" : email;
        this.remark = remark == null ? "" : remark;
    }

    /**
     * 正常/冻结切换（1↔0）。
     */
    public void toggleStatus() {
        this.status = status == CustomerUserStatus.NORMAL ? CustomerUserStatus.FROZEN : CustomerUserStatus.NORMAL;
    }

    /**
     * 重构工厂：仅供持久化层重建领域对象，绕过创建校验。
     * <p>所有字段（含 null）原样赋值；状态由调用方经 {@link CustomerUserStatus#fromCode} 还原后传入。
     * createdAt/updatedAt 为读侧展示字段（响应视图需要），写侧由持久层维护。</p>
     */
    public static CustomerUserDo restore(Long id, Integer userNo, String username, String name,
                                       String phone, String email, CustomerUserStatus status,
                                       Integer merchantNo, String remark,
                                       LocalDateTime createdAt, LocalDateTime updatedAt) {
        CustomerUserDo user = new CustomerUserDo();
        user.id = id;
        user.userNo = userNo;
        user.username = username;
        user.name = name;
        user.phone = phone;
        user.email = email;
        user.status = status;
        user.merchantNo = merchantNo;
        user.remark = remark;
        user.createdAt = createdAt;
        user.updatedAt = updatedAt;
        return user;
    }

    /**
     * 仅供仓储实现回填持久化主键（insert 后 MyBatis-Plus 回填），业务代码不得调用。
     */
    public void assignId(Long id) {
        this.id = id;
    }

    /**
     * 回填平台用户编号（领域服务登记时调用）：非空校验。
     */
    public void assignUserNo(Integer userNo) {
        if (userNo == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "userNo不能为空");
        }
        this.userNo = userNo;
    }

    // ==================== getter（无 setter） ====================

    public Long getId() {
        return id;
    }

    public Integer getUserNo() {
        return userNo;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public CustomerUserStatus getStatus() {
        return status;
    }

    public Integer getMerchantNo() {
        return merchantNo;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
