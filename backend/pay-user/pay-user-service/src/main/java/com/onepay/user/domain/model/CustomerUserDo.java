package com.onepay.user.domain.model;

import com.onepay.user.domain.enums.CustomerUserStatus;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 普通用户领域对象（数据载体）：商户的终端客户。
 * <p>业务规则（字段校验、默认值、编号生成、状态迁移）由领域服务
 * {@code CustomerUserService} 承载，本类不再包含行为方法；层间转换统一由 MapStruct converter 完成。</p>
 * <p>用户编号 userNo 为平台生成的纯数字编号（语义同 t_merchant.merchant_no）；
 * v1 无密码列，普通用户登录后续迭代。</p>
 */
@Data
public class CustomerUserDo {

    /**
     * 主键（持久化层回填，不对外暴露）
     */
    private Long id;

    /**
     * 用户编号，平台生成，全局唯一
     */
    private Integer userNo;

    /**
     * 登录名 / 昵称
     */
    private String username;

    /**
     * 姓名
     */
    private String name;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 状态
     */
    private CustomerUserStatus status;

    /**
     * 所属商户编号
     */
    private Integer merchantNo;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间（读侧展示字段，写侧由持久层维护）
     */
    private LocalDateTime updatedAt;
}
