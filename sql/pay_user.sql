-- 聚合支付：用户服务库 pay_user
-- 包含：管理端用户（登录本管理后台的操作人员）、普通用户（商户终端客户）
-- 两类用户完全独立：分表、分域、分端点，互不混用。
CREATE DATABASE IF NOT EXISTS `pay_user` DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;
USE `pay_user`;

-- 管理端用户：登录本管理后台的操作人员（管理员/运营），用户名 admin 为超级管理员，业务上不可禁用

CREATE TABLE `t_admin_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '用户名，全局唯一',
  `name` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '姓名',
  `role` TINYINT NOT NULL DEFAULT 1 COMMENT '角色：1-管理员 ADMIN 2-运营 OPERATOR',
  `email` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '联系邮箱',
  `phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
  `password_hash` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '密码哈希（BCrypt）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-启用 0-禁用',
  `last_login_at` DATETIME NULL DEFAULT NULL COMMENT '最后登录时间，NULL 表示尚未登录',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_username` (`username`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-管理端用户表';

-- 普通用户：商户的终端客户，user_no 为平台生成的纯数字编号（语义同 t_merchant.merchant_no）。
-- v1 无密码列，普通用户登录后续迭代。

CREATE TABLE `t_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_no` INT NOT NULL DEFAULT 0 COMMENT '用户编号，平台生成，全局唯一',
  `username` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录名/昵称',
  `name` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '真实姓名',
  `phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '手机号',
  `email` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '联系邮箱',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-冻结',
  `merchant_no` INT NOT NULL DEFAULT 0 COMMENT '所属商户编号，关联 t_merchant.merchant_no',
  `remark` VARCHAR(256) NOT NULL DEFAULT '' COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_no` (`user_no`),
  KEY `idx_merchant_no` (`merchant_no`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-普通用户表（普通用户登录后续迭代）';
