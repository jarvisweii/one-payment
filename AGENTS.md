# Repository Guidelines

## Project Overview

`one-payment` — 聚合支付系统（Java 21 / Spring Boot 3.2.5 / MyBatis-Plus）。模块：

后端代码位于 `backend/`，前端位于 `frontend/`。后端模块：

- `backend/pay-parent` — 版本母版（父 POM，纯 dependencyManagement，无 `<modules>`）
- `backend/pay-common` — 公共件（ApiResponse / 异常体系 / 错误码接口 / 分页 / 工具）
- `backend/pay-order-service` — 订单服务
- `backend/pay-merchant-service` — 商户服务
- `backend/pay-user-service` — 用户服务

## Key Directories

- `backend/sql/` — 各库 DDL 与建表规范 `backend/sql/CONVENTIONS.md`（单号规范、审计三列等硬性规则）
- `docs/STRUCTURE.md` — 结构定案与迁移路线
- `docs/error-codes.md` — 全局错误码段分配表
- `backend/pay-order-service/MODEL.md` — 代码范式（分层 + 充血模型 + MapStruct 铁律），后续服务样板

## Development Commands

Maven：`~/tools/apache-maven-3.10/libexec/bin/mvn`，JDK 21。构建顺序 parent → common → 各业务服务：

```bash
bash backend/scripts/build-all.sh                  # 全仓构建
cd backend/pay-common && ~/tools/apache-maven-3.10/libexec/bin/mvn -q install
cd backend/pay-order-service && ~/tools/apache-maven-3.10/libexec/bin/mvn -q test
bash backend/sql/verify_schema.sh                  # DDL 校验（MySQL 操作由用户手动执行）
```

## Code Conventions & Common Patterns

MVC + 充血模型 + Repository + MapStruct 双转换器；领域实体位于 `service/domain/`，静态工厂 create/restore，禁 setter。范式详见 `backend/pay-order-service/MODEL.md`。

## Important Conventions

- 类名不改；禁连数据库（DDL/数据操作由用户手动执行）。
- 不改 pay-parent / pay-common 的 pom.xml。
- 单号规范见 `backend/sql/CONVENTIONS.md`；错误码分配见 `docs/error-codes.md`。
- 配置：`application.yml` 不设默认 active profile，敏感配置用 `${ENV_VAR}` 占位。
