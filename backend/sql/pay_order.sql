-- 聚合支付：订单服务库 pay_order
-- 当前仅订单域（t_order + t_channel_callback）；代付/退款表后续重新设计。
-- 2026-10-23 删除代付/退款功能：t_payout_order、t_refund_order 两张表及对应代码整体移除。
--   · t_order 订单：状态 0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款
--     （5/6 退款态保留作为表结构兼容；refund_amount 累计退款字段同步保留）；
--   · t_channel_callback 渠道回调流水：当前支付回调，退款/代付回调预留。
-- 幂等键：订单表维护 uk_merchant_out_trade(merchant_no, out_trade_no)，同商户内商户单号唯一。
-- 渠道回调流水 t_channel_callback 与订单表无关，保持原样。

CREATE DATABASE IF NOT EXISTS `pay_order` DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;
USE `pay_order`;

-- 订单表：全部订单字段同表（渠道/方式、渠道单号、错误信息、退款累计与关键时间）

CREATE TABLE `t_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '平台订单号，全局唯一（P 前缀）',
  `merchant_no` INT NOT NULL DEFAULT 0 COMMENT '商户编号，关联 t_merchant.merchant_no',
  `out_trade_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '商户订单号（同商户内唯一）',
  `amount` BIGINT NOT NULL DEFAULT 0 COMMENT '订单金额，单位分',
  `currency` VARCHAR(8) NOT NULL DEFAULT 'CNY' COMMENT '币种，三位货币代码',
  `notify_url` VARCHAR(256) NOT NULL DEFAULT '' COMMENT '异步通知地址',
  `status` INT NOT NULL DEFAULT 0 COMMENT '订单域状态：0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款',
  `pay_channel` TINYINT NOT NULL DEFAULT 0 COMMENT '支付渠道：0-未知 1-微信支付 2-支付宝 3-银联',
  `pay_type` TINYINT NOT NULL DEFAULT 0 COMMENT '支付方式：0-未知 1-JSAPI 2-NATIVE扫码 3-H5 4-APP 5-付款码',
  `subject` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '商品标题',
  `channel_order_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '渠道交易单号',
  `err_code` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '渠道错误码',
  `err_msg` VARCHAR(256) NOT NULL DEFAULT '' COMMENT '渠道错误信息',
  `refund_amount` BIGINT NOT NULL DEFAULT 0 COMMENT '累计退款金额，单位分',
  `expire_time` DATETIME NULL DEFAULT NULL COMMENT '订单失效时间',
  `pay_time` DATETIME NULL DEFAULT NULL COMMENT '支付成功时间',
  `close_time` DATETIME NULL DEFAULT NULL COMMENT '订单关闭时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_merchant_out_trade` (`merchant_no`, `out_trade_no`),
  KEY `idx_channel_order_no` (`channel_order_no`),
  KEY `idx_merchant_created` (`merchant_no`, `created_at`),
  KEY `idx_merchant_status_created` (`merchant_no`, `status`, `created_at`),
  KEY `idx_channel_pay_time` (`pay_channel`, `pay_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-订单表';

-- 渠道异步通知原始记录：收到回调 -> 落库流水 -> 解析处理更新状态

CREATE TABLE `t_channel_callback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `callback_no` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '平台回调流水号，平台生成，全局唯一',
  `order_no` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '关联平台单号：当前支付回调对应 t_order.order_no（退款/代付回调预留）',
  `pay_channel` TINYINT NOT NULL DEFAULT 0 COMMENT '支付渠道：0-未知 1-微信支付 2-支付宝 3-银联',
  `callback_type` TINYINT NOT NULL DEFAULT 1 COMMENT '回调类型：1-支付回调（当前仅处理此项）；2-退款 3-代付预留',
  `http_status` INT NOT NULL DEFAULT 0 COMMENT '渠道响应状态码',
  `process_status` INT NOT NULL DEFAULT 0 COMMENT '处理状态：0-待处理 1-处理成功 2-处理失败',
  `raw_data` TEXT NULL COMMENT '原始报文',
  `fail_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
  `process_err_msg` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '处理失败原因',
  `process_time` DATETIME NULL DEFAULT NULL COMMENT '处理完成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` DATETIME NULL DEFAULT NULL COMMENT '删除时间，NULL表示未删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_callback_no` (`callback_no`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='聚合支付-渠道回调流水表';
