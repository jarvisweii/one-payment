# 数据库建表规范（硬性规则，所有表必须遵守）

1. 表名以 `t_` 开头。
2. 主键 `id`，BIGINT，自增（AUTO_INCREMENT）。
3. 每表至少一个业务唯一索引，`uk_` 前缀；普通索引用 `idx_` 前缀。
4. 最后三个字段必须是 `created_at`、`updated_at`、`deleted_at`，类型均为 DATETIME：`created_at` 与 `updated_at` 为 NOT NULL DEFAULT CURRENT_TIMESTAMP，`updated_at` 额外加 ON UPDATE CURRENT_TIMESTAMP；`deleted_at` 为 NULL DEFAULT NULL（软删标记，NULL 表示未删除）。
5. 每个字段必须写 COMMENT，表必须写表级 COMMENT。
6. 类型/开关字段用 TINYINT，状态字段用 INT。
7. NOT NULL 字段必须有默认值；业务时间字段（如 pay_time、audit_time）允许 NULL DEFAULT NULL，NULL 表示尚未发生。

## 附加约定（本仓库既定口径）

- 金额一律 BIGINT，单位：分。
- 密钥/私钥列用 VARCHAR(512)，平台侧加密后存储（见 t_app_channel_config_secret）。
- 单号列长度：平台单号 VARCHAR(50)，商户单号/渠道单号 VARCHAR(64)。
- 微服务拆库：一个服务一个库、一个 SQL 文件（pay_order.sql 订单服务、pay_merchant.sql 商户服务），文件内含 CREATE DATABASE IF NOT EXISTS + USE。
- 商户未传商户单号（out_trade_no）时平台代生成，必须保证全局唯一（如随机/雪花后缀），防止撞 uk_merchant_out_trade_no。
- 建表后校验：bash sql/verify_schema.sh（临时库灌入 + SHOW CREATE TABLE 抽查）。

## 订单分表模式（2026-10-23 定案；2026-10-23 收口：仅订单域）

- **当前仅订单表 `t_order`**：承载订单全部字段（公共字段与专属字段同表），不存在公共主表与类型扩展表。**代付/退款表预留，恢复时按同规范新增**（`t_payout_order` / `t_refund_order`，各自独立成表、各带本域状态机与唯一键）。
- **单状态列**：每表 `status` 即本域状态机（订单 0-6：0-待支付 1-支付中 2-支付成功 3-支付失败 4-已关闭 5-已全额退款 6-已部分退款），不做跨类型公共状态与 `toCommonCode()` 映射；读写与分页都是单表操作。订单表 5/6 退款态与 `refund_amount` 列保留作为表结构兼容。
- **各自唯一键**：每表 `uk_order_no(order_no)` 与 `uk_merchant_out_trade(merchant_no, out_trade_no)`——幂等键按表隔离，订单表与代付表（恢复后）的商户单号可以重名。
- **审计列**：遵守硬规则第 4 条，`created_at` / `updated_at` / `deleted_at` 置于列尾。
- **硬规则沿用**：`t_` 前缀、`id` 自增主键、`uk_`/`idx_` 前缀、全列 COMMENT、NOT NULL 有默认值、金额 BIGINT 分、状态 INT、类型 TINYINT。
