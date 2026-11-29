package com.onepay.user.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 管理端用户实体，映射 t_admin_user（status：1-启用 0-禁用）。
 */
@Data
@TableName("t_admin_user")
public class AdminUserPo {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户名，全局唯一
     */
    private String username;

    /**
     * 姓名
     */
    private String name;

    /**
     * 角色：1-管理员 2-运营
     */
    private Integer role;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 密码哈希（BCrypt）
     */
    private String passwordHash;

    /**
     * 状态：1-启用 0-禁用
     */
    private Integer status;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginAt;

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
