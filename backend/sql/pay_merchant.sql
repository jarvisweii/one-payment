-- 聚合支付：商户服务库 pay_merchant
-- 包含：商户、应用渠道配置、应用渠道密钥（主数据归商户服务管辖）
-- 拆表说明见 t_app_channel_config 表定义前的注释
CREATE DATABASE IF NOT EXISTS `pay_merchant` DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;
USE `pay_merchant`;

-- 商户入驻信息：平台生成 merchant_no -> 后台审核 -> 启用/禁用

CREATE TABLE `t_merchant` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `merchant_no` INT NOT NULL DEFAULT 0 COMMENT '商户编号，平台生成，全局唯一',
  `name` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '商户名称',
  `contact` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '联系人',
  `phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
  `email` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '联系邮箱',
  `fee_rate` INT NOT NULL DEFAULT 0 COMMENT '费率，万分比（60=0.6%）',
  `app_id` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '平台分配的应用ID（登录/签名主体）',
  `status` INT NOT NULL DEFAULT 0 COMMENT '商户状态：0-待审核 1-启用 2-禁用 3-审核拒绝',
  `audit_time` DATETIME NULL DEFAULT NULL COMMENT '审核时间',
  `audit_by` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '审核人',
  `remark` VARCHAR(256) NOT NULL DEFAULT '' COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_merchant_no` (`merchant_no`),
  UNIQUE KEY `uk_app_id` (`app_id`),
  KEY `idx_name` (`name`),
  KEY `idx_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-商户表';

-- 商户密钥对：审核通过后平台为商户生成 RSA 2048 密钥对（商户对 + 平台对各一行，uk_merchant_no + type 唯一定位）。
-- 存储选型（定案）：密钥存 DB 行而非文件——备份/审计与商户生命周期一致，文件易腐烂且易泄漏；
-- 下载端点按存储值即时生成文件。public_key 为 Base64（X.509），private_key 为 Base64（PKCS#8），
-- 平台侧存储——本服务暂不做列级明文加密，留待安全批次（参见 CONVENTIONS.md 密钥列加密口径）。

CREATE TABLE `t_merchant_key_pair` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `merchant_no` INT NOT NULL DEFAULT 0 COMMENT '商户编号，关联 t_merchant.merchant_no',
  `type` TINYINT NOT NULL DEFAULT 1 COMMENT '密钥对类型：1-商户密钥对 2-平台密钥对',
  `public_key` VARCHAR(2048) NOT NULL COMMENT '公钥，Base64（X.509）',
  `private_key` VARCHAR(3072) NOT NULL COMMENT '私钥，Base64（PKCS#8），平台侧存储',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_merchant_type` (`merchant_no`, `type`),
  KEY `idx_merchant` (`merchant_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-商户密钥对表';

-- 拆表说明：本表为主表，仅存应用基础信息与各渠道明文配置标识（app_id/mch_id 等）；
-- app_secret 与各渠道私钥/API密钥属敏感凭据，拆分至 t_app_channel_config_secret 表（一对一，同库内）。
-- 拆表理由：1) 凭据读写频率与普通配置不同，便于单独做访问控制/审计；2) 降低主表误泄漏面（后台列表查询无需带出密钥列）。
-- 商户下可有多个应用（app_id），每个应用按渠道独立配置支付参数。

CREATE TABLE `t_app_channel_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_no` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '应用编号，平台生成，全局唯一',
  `merchant_id` BIGINT NOT NULL DEFAULT 0 COMMENT '商户ID，关联 t_merchant.id',
  `app_name` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '应用名称',
  `status` INT NOT NULL DEFAULT 1 COMMENT '应用状态：0-禁用 1-启用',
  `wx_app_id` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '微信应用ID（AppID）',
  `wx_mch_id` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '微信商户号（mch_id）',
  `alipay_app_id` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '支付宝应用ID（AppID）',
  `union_mch_id` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '银联商户号',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_no` (`app_no`),
  UNIQUE KEY `uk_merchant_app_name` (`merchant_id`, `app_name`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-应用渠道配置表';

CREATE TABLE `t_app_channel_config_secret` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_config_id` BIGINT NOT NULL DEFAULT 0 COMMENT '应用渠道配置ID，关联 t_app_channel_config.id',
  `app_secret` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '应用签名密钥，平台侧加密存储',
  `wx_api_v3_key` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '微信APIv3密钥，平台侧加密存储',
  `alipay_private_key` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '支付宝应用私钥，平台侧加密存储',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_config_id` (`app_config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-应用渠道密钥表（加密存储）';
