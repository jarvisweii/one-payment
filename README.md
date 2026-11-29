# one-payment

## 项目简介

聚合支付系统。仓库包含后端 Java 服务与管理端前端；管理端前端位于 `frontend/`（React 18 + TypeScript + Vite + Ant Design 5），内置 mock API 层，可独立运行无需后端。

## 目录结构

- `backend/` — 后端（Java 21 + Spring Boot）
  - `backend/pay-parent/` — Maven 父工程
  - `backend/pay-common/` — 公共模块
  - `backend/pay-order/` — 订单服务（pay-order-api 对外契约【规划未建】 + pay-order-service 实现）
  - `backend/pay-merchant/` — 商户服务（同构：api + service）
  - `backend/pay-user/` — 用户服务（同构：api + service）
  - `backend/sql/` — 数据库脚本
  - `backend/scripts/` — 构建脚本
- `docs/` — 文档
- `frontend/` — 管理端前端

## 前端启动

```bash
cd frontend
npm install
npm run dev
```

构建：`npm run build`；代码检查：`npm run lint`。

## 登录账号

- `admin / admin123`（管理员）
- `operator / operator123`（运营，只读权限）

## 数据说明

前端使用 mock 内存数据，刷新页面即重置；登录态保存在 localStorage（key：`op_admin_auth`）。

## 后端

构建见 `AGENTS.md` 与 `backend/scripts/build-all.sh`。
