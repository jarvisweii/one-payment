package com.onepay.user.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 普通用户实体，映射 t_user（status：1-正常 0-冻结）。
 * <p>v1 无密码列，普通用户登录后续迭代。</p>
 */
@Data
@TableName("t_user")
public class CustomerUserPo {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户编号，平台生成，全局唯一
     */
    private Integer userNo;

    /**
     * 登录名/昵称
     */
    private String username;

    /**
     * 真实姓名
     */
    private String name;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 联系邮箱
     */
    private String email;

    /**
     * 状态：1-正常 0-冻结
     */
    private Integer status;

    /**
     * 所属商户编号，关联 t_merchant.merchant_no
     */
    private Integer merchantNo;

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
     * 删除时间，NULL 表示未删除。
     * 使用 @TableLogic 映射 DATETIME 软删列：value="null" 期望逻辑未删除条件生成 deleted_at IS NULL，
     * delval="NOW()" 期望删除时写入当前时间。
     */
    @TableLogic(value = "null", delval = "NOW()")
    private LocalDateTime deletedAt;
}
