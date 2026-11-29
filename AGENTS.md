# AGENTS.md — 约束入口

`one-payment` — 聚合支付系统。后端 Java 21 / Spring Boot 3.2.5 / MyBatis-Plus（`backend/`），管理端前端 React 18 + TypeScript + Vite + Ant Design 5（`frontend/`）。

## 约束文件地图（改哪里，先读哪个）

| 范围 | 文件 |
|---|---|
| 后端全部模块（架构 / 范式 / 建表 / 模块红线 / 已知缺口） | `backend/AGENTS.md` |
| 前端 | `frontend/AGENTS.md` |
| 错误码登记表（各服务 ErrorCode 枚举 Javadoc 引用它） | `docs/error-codes.md` |

## 铁律速览（细则在上述约束文件）

1. **禁连数据库**：DDL / 数据操作由用户手动执行；Agent 只改 `backend/sql/` 下的 SQL 文件。
2. **跨服务禁直连对方数据库**；服务间调用统一走 Dubbo，只允许依赖对方 `pay-xxx-api` 契约模块，禁止依赖对方 service 模块。
3. **领域状态只能经实体行为方法变更**，禁直改 status 字段。
4. **类名不改**：重命名类 / 表 / URL 需用户拍板。
5. **重要架构取舍（分表、拆服务、跨服务调用、引入框架 / 中间件、改分层）先给方案待用户拍板**；拍板后把结论写进对应约束文件（后端 `backend/AGENTS.md`，前端 `frontend/AGENTS.md`），不留独立决策记录。

## 裁定顺序

编译/测试报错 > CI 门禁 > Spotless > 约束文件 > 代码注释。文档与代码现状冲突：以代码为准并明确回报差异，不静默改代码迁就文档，也不静默改文档迁就代码。

## 提交规范

提交信息遵循 Conventional Commits：`feat(scope): 描述` / `fix(scope):` / `refactor(scope):` / `docs(scope):` / `chore(scope):`；scope 用模块或区域名（backend、common、frontend 等），描述用中文。

## 常用命令

```bash
bash backend/scripts/build-all.sh                    # 全仓构建（按依赖序串联）
cd backend/pay-order/pay-order-service && mvn -q test   # 单模块测试（其余服务同理，路径 backend/pay-xxx/pay-xxx-service）
bash backend/sql/verify_schema.sh                    # DDL 校验（MySQL 操作由用户手动执行）
cd frontend && npm run lint && npm run build         # 前端检查与构建
```
