# backend/AGENTS.md — 后端约束（唯一入口）

覆盖 `backend/` 全部模块（pay-parent / pay-common / 三个业务服务）。本文是后端约束的合并单文件：架构总纲、代码范式、建表规范与各模块红线。

配套文档：根目录 `AGENTS.md`（全局入口）｜`docs/error-codes.md`（错误码登记表，被各服务 ErrorCode 枚举 Javadoc 引用，唯一权威）。

## 1. 技术栈与版本

- Java 21 / Spring Boot 3.2.5 / MyBatis-Plus 3.5.7 / MapStruct 1.5.5.Final / Lombok 1.18.32 / springdoc-openapi 2.5.0
- RPC：Apache Dubbo（服务间调用唯一通道；注册中心选型待定案，环境配置一律 `${ENV_VAR}` 占位）
- 版本单点：pay-parent `<revision>1.0.0-SNAPSHOT</revision>` + flatten-maven-plugin；所有模块的 parent / project / 内部依赖版本一律 `${revision}`
- 数据库：MySQL / utf8mb4；金额 BIGINT 分；状态 INT、类型/开关 TINYINT

## 2. 模块地图与依赖边界

```
backend/
├── pay-parent/            版本母版：无 <modules>，只管版本与全局编译配置
├── pay-common/            公共件：ApiResponse / ErrorCode 接口 / 异常体系 / 分页 / 工具
├── pay-order/             订单服务分组目录（仅物理分组，非 Maven 聚合器）
│   ├── pay-order-api/         对外契约：Dubbo 接口 + DTO          【规划未建】
│   └── pay-order-service/     服务实现  库 pay_order（t_order；t_channel_callback 表保留、代码未接入）
├── pay-merchant/          商户服务分组目录
│   ├── pay-merchant-api/      对外契约：MerchantApi + 契约 Dto（已建，Dubbo 实现未接）
│   └── pay-merchant-service/  服务实现  库 pay_merchant（t_merchant、t_merchant_key_pair；t_app_channel_config(+_secret) DDL 已备、代码未落地）
├── pay-user/              用户服务分组目录
│   ├── pay-user-api/          对外契约                            【规划未建】
│   └── pay-user-service/      服务实现  库 pay_user（t_admin_user、t_user）
├── sql/                   各库 DDL + verify_schema.sh
└── scripts/               build-all.sh（parent → common → 各 api → 各 service）
```

> **目录分组（2026-11-29 定为目标结构）**：每个服务的 `pay-xxx-api` 与 `pay-xxx-service` 统一放进分组目录 `backend/pay-xxx/`。分组目录只是物理分组，**不放聚合 POM**，Maven 关系仍靠 parent 继承与依赖声明。现状：三个 `pay-xxx-service` 已于 2026-11-29 归入各自分组目录；`pay-xxx-api` 建立后自动落位。

依赖硬边界：

- `pay-parent ←(parent 继承)─ pay-common ←(compile 依赖)─ 各 `xxx-api` 与 `xxx-service`；`xxx-service` 依赖自己的 `xxx-api`（实现其接口）
- 服务间调用**统一走 Dubbo**：调用方只依赖被调方的 `pay-xxx-api` 契约模块（`@DubboReference`），禁止依赖对方 service 模块、禁止服务间 HTTP 互调、禁止直连对方数据库
- 一个服务一个库一个 SQL 文件（`backend/sql/pay_*.sql`）；服务代码禁止出现其他服务库的 Entity / Mapper / 数据源
- pay-common 不含业务概念（内容边界见 §6.2）

## 3. 服务边界与 API 面貌（当前实际端点）

| 服务 | 端点 | 错误码段 | 鉴权 |
|---|---|---|---|
| pay-order-service | `POST /api/v1/orders`（创建）、`POST /api/v1/orders/batch`（批量）、`GET /api/v1/orders/{orderNo}`（单查）、`GET /api/v1/admin/orders`（管理端分页） | 3xxx | 未接入 |
| pay-merchant-service | `/api/v1/admin/merchants`：GET 分页、POST 创建、PUT `/{merchantNo}`（更新申请）、POST `/change-requests/{requestNo}/audit`（变更审核）、GET `/change-requests`（流水分页）、GET `/change-requests/{requestNo}`（流水详情）、POST `/{merchantNo}/toggle-status`、GET `/{merchantNo}`、GET `/{merchantNo}/keys/{type}/download`（密钥下载） | 2xxx | 未接入 |
| pay-user-service | `/api/v1/admin/users`：GET 分页、POST、PUT `/{username}`、POST `/{username}/toggle-status`、POST `/{username}/reset-password`；`/api/v1/admin/customer-users`：GET 分页、POST、PUT `/{userNo}`、POST `/{userNo}/toggle-status` | 7xxx | 未接入（密码 BCrypt 哈希，PasswordEncoder 已就位） |

- 对外契约模块：`pay-merchant-api` 已建（MerchantApi + 契约 Dto，见 §4.3）；`pay-order-api` / `pay-user-api` 规划未建——Dubbo 接口 + DTO；前端 HTTP 契约仍留在 service 模块 adapter 层。
- 统一响应 `ApiResponse`（pay-common）；全局异常兜底 `GlobalExceptionHandler`（pay-common），服务可叠加专属 `@RestControllerAdvice` 处理服务特有异常。
- 渠道回调入口与商户 HMAC 签名鉴权的**实现已移除**（`t_channel_callback` 表保留、无对应代码）。恢复鉴权时按既定方案落地，不引 Spring Security：请求头 `X-Merchant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`，签名串 `merchantId\nMETHOD\nrequestURI\ntimestamp\nnonce\nbody`（HMAC-SHA256 小写 hex、常量时间比较），时间窗 5 分钟，nonce 防重放（生产换 Redis `SETNX + TTL`），白名单仅 swagger / api-docs / actuator；商户隔离：请求 merchantNo 必须等于认证商户，单查越权按「不存在」返回。
- `application.yml` 不设默认 active profile（启动显式指定）；敏感配置一律 `${ENV_VAR}` 占位，禁止提交明文密钥。

## 4. 代码范式（分层架构：adapter / app / domain / infrastructure，全服务通用）

> **范式变更（2026-11-29 用户拍板）：放弃充血模型**。领域对象改为数据载体（`@Data`，字段 + 领域枚举 + 常量），
> 业务规则（字段校验、默认值、单号生成、状态迁移、查重）集中在领域服务；层间对象转换全部由 MapStruct converter 完成，
> 不再由领域静态工厂 / 行为方法承担组装与迁移。

> **迁移状态**：存量代码已于 2026-11-29 完成 §4 四层迁移（三个服务均为 adapter / app / domain / infrastructure 结构，ArchUnit 按 §4.7 依赖规则守护）。**命名 / 对象 / 转换器规范（Dto / Cmd / Do / Po 后缀、adapter 入参 record、MapStructPlus）为 2026-11-29 新增定案，代码迁移待执行（清单见 §10）**。Dubbo 与 `pay-xxx-api` 契约模块仍为规划未建（§4.3 / §11），无调用点不预建（YAGNI）。

### 4.1 分层与包结构（自上而下：adapter → app → domain → infrastructure）

```
com.onepay.xxx/
├── adapter/          接入适配层：所有入站触发源的协议适配
│   ├── controller/     HTTP（面向前端管理端）
│   ├── rpc/            Dubbo 服务实现（@DubboService，实现本服务 api 模块接口）
│   ├── mq/             MQ 消费者
│   ├── job/            定时任务触发器（@Scheduled / 调度平台 Handler）
│   ├── dto/            面向前端的 HTTP 入参契约（Dto，record）
│   ├── vo/             面向前端的视图（Vo，出参）
│   └── converter/      Dto↔Cmd、Do→Vo 转换（MapStructPlus）
├── app/              应用层：用例编排（XxxAppService / XxxAppServiceImpl），不承载业务规则
│   ├── model/          编排入参（XxxCmd 写命令 / XxxQuery 读查询，record）
│   └── impl/           应用服务实现（事务边界 / 委托领域工厂与仓储）
├── domain/           领域层：业务规则唯一归属地
│   ├── model/          领域对象（数据载体：字段 + 领域枚举 + 常量，无行为方法）
│   ├── service/        领域服务接口（实现类位于 service/impl/，@Service 注入仓储接口；domain 层唯一 Spring 豁免点）
│   ├── repository/     仓储接口（实现由 infrastructure 提供）
│   ├── gateway/        外部服务防腐层接口（实现由 infrastructure 提供）
│   └── enums/          领域枚举（带语义方法）
└── infrastructure/   基础设施层：技术实现（依赖倒置的实现侧）
    ├── config/         各类配置（MyBatis、Dubbo、Redis、线程池、安全…）
    ├── persistence/    MySQL：entity / mapper / repositoryimpl
    ├── cache/          Redis 封装
    ├── client/         外部 Dubbo 消费封装（@DubboReference + 防腐转换）
    ├── mq/             消息生产者封装
    └── converter/      entity ↔ 领域模型转换（MapStruct）
```

**依赖规则（强制，迁移后由 ArchUnit 守护）**：

- `adapter → app → domain`；**domain 不依赖任何其他层**（纯 Java，禁 Spring / MyBatis / Redis / Dubbo 注解与 import）。
- `infrastructure` 只依赖 domain（实现其 repository / gateway 接口），禁止依赖 adapter / app。
- `adapter` 依赖 app、domain（仅限 Do 的出参转换）与自身 api 模块，禁止直接依赖 infrastructure。
- `app` 只依赖 domain 与自身 api 模块（入参为 `XxxCmd` / domain 查询对象），禁止依赖 adapter / infrastructure——**Dto 不进 app**。
- domain 持有的 repository / gateway **接口由 infrastructure 提供实现**（依赖倒置 + Spring 注入）——这是 domain「触达 infra 能力」的唯一方式；domain 不 import infrastructure 的任何类。

### 4.2 各层职责与禁止事项

- **adapter**：只做协议适配——参数绑定与 JSR-380 校验、认证凭证提取、`XxxDto → XxxCmd` 与 `XxxDo → XxxVo` 转换（MapStructPlus）、调用 app、响应组装与错误码映射；不写业务规则。Dubbo 实现（`rpc/`）与本服务 api 模块接口一一对应。
- **app**：编排用例——应用服务统一命名 `XxxAppService` / `XxxAppServiceImpl`（管理端口径 `XxxAdminAppService`）；事务边界（`@Transactional(rollbackFor = Exception.class)`）、**Cmd/Query → Do 的转换在此完成**（`app/converter` 经 MapStruct 由 Cmd 映射为 Do；单号 / 状态 / 默认值由领域服务在 Do 上赋值）、调度领域服务、返回 Do；不写业务规则（校验、状态迁移、业务判定归 domain）。并发状态推进（回调 / 运维触发）用「`SELECT ... FOR UPDATE` 行锁 + 终态幂等（已是目标终态直接返回，相反终态抛域状态异常）」模式。
- **domain**：业务规则唯一归属——领域服务（校验 / 默认值 / 单号 / 状态迁移 / 查重口径）、数据载体、repository / gateway 接口、领域枚举。**领域服务写方法入参一律为 `XxxDo`**（不接 Cmd / 散字段）；读 / 定位方法以业务主键或 Query 对象查询。
- **infrastructure**：技术实现——repositoryImpl（MyBatis-Plus，Wrapper / 分页细节封死在 Impl）、cache、client、mq producer、config；mapper / entity / SQL 细节不出本层。

### 4.3 对外契约模块 pay-xxx-api

- 每个服务两个模块：`pay-xxx-api`（对外契约）+ `pay-xxx-service`（实现，依赖自己的 api 模块）。
- 物理位置：两者统一放在分组目录 `backend/pay-xxx/` 下（§2 目录分组）。
- **api 模块内容**：Dubbo 接口（`XxxApi`，包 `com.onepay.xxx.api`）+ 入参 / 出参契约对象（`XxxReqDto` / `XxxRespDto`，命名同 §4.4 Dto 后缀）+ 跨服务共享的枚举 / 常量。
- **api 模块约束**：纯 POJO + 接口；禁 Spring / Web / MyBatis 依赖与任何实现类；字段演进只加不删（序列化兼容）。
- 面向前端的 HTTP DTO 不进 api 模块（留 `adapter/dto/`），前端契约不走 Dubbo。
- pay-merchant-api 已建（2026-11-29：MerchantApi 契约 + Dto，纯 POJO，service pom 已依赖）；pay-order-api / pay-user-api 规划未建。

### 4.4 对象分类与命名（Dto / Cmd / Do / Po / Vo）

五类对象的**类定义**唯一归属其层，后缀固定（2026-11-29 定案；一律 `Dto/Cmd/Do/Po/Vo` 驼峰后缀，不用全大写 DTO/DO/PO/VO）：

| 层 | 对象 | 命名 | 形态 | 边界 |
|---|---|---|---|---|
| adapter（入参） | HTTP 请求契约 | `XxxDto`：请求 `XxxReqDto`、分页查询 `XxxPageQueryDto` | **一律 record（不可变）** | Dto 不出 adapter 层（app / domain / infrastructure 不得引用） |
| adapter（出参） | 前端视图 | `XxxVo`（OrderVo / MerchantVo…） | @Data class 或 record | Vo 不出 adapter 层（仅 adapter 内 Do→Vo 转换后返回前端） |
| app | 编排入参 | 写命令 `XxxCmd`（批量 `XxxBatchCmd`）；读查询复用 domain 的 `XxxPageQuery` | record | app 出参为领域对象 Do；Cmd 不进 domain |
| domain | 领域对象 | `XxxDo`（OrderDo / MerchantDo / AdminUserDo…） | 数据载体：`@Data`（字段 + 领域枚举 + 常量），无行为方法 | Do 的定义唯一归 domain；业务规则由 domain/service 承载；app / adapter / infra 经 converter 读写 |
| infrastructure | 持久化对象 | `XxxPo`（OrderPo / MerchantPo…） | @Data（表映射，纯 getter/setter） | Po 不出 infrastructure（仓储接口出入参均为 Do） |
| pay-common | 通用载体 | `PageResult<T>`（不套 Do 后缀） | record | 分页结果载体（total + 当前页数据），跨服务共用；仓储接口、领域服务、app 出参统一返回本对象。职责区分：`Page` 为对外分页视图载体、`PageResponse` 为 HTTP 响应包装，属命名规则显式例外 |

- 前端视图 Vo 与 Dubbo 契约 Dto（`xxx-api` 的 `XxxReqDto` / `XxxRespDto`）**分离**：二者字段可能相近但演进节奏独立，不得混用。
- 对象流向（以创建订单为例）：
  `OrderCreateReqDto`(record, adapter) →(MapStruct converter)→ `OrderCreateCmd`(app) →(app/converter: Cmd→Do)→ `OrderDo`
  →(领域服务校验 / 单号 / 默认值)→(仓储接口)→ infra 内 `OrderDo ↔ OrderPo` 转换；
  查询链：`OrderPo` →(infra 转换)→ `OrderDo` →(adapter/converter)→ `OrderVo` 返回前端。

### 4.5 转换与防腐（MapStructPlus）

- 层间转换统一使用 **MapStructPlus**（取代 MapStruct；版本由 pay-parent dependencyManagement 托管）：简单同构映射用 `@AutoMapper` 声明，含委托 / 派生逻辑的转换器实现其 `Converter<S, T>` 接口；**禁止手写 toPo / toDo / toRespDto 等字段拷贝私有方法**。
- 转换只发生在层边界，层内不转：
  - `adapter/converter`：`XxxDto → XxxCmd`（入站）、`XxxDo → XxxVo`（出站）；
  - `app/converter`：`XxxCmd → XxxDo`——领域对象为数据载体，MapStruct 直接映射；单号 / 状态 / 默认值 / 校验由领域服务在入参 Do 上完成（提交后仍由同一对象返回）；
  - `infrastructure/converter`：`XxxDo ↔ XxxPo`（`toPo` / `updatePo` 写侧 id / createdAt / updatedAt / deletedAt 一律 ignore；`toDo` 由 Po 逐字段回填，枚举经 `fromCode` 还原）。
- 字段名不一致或派生字段（如 statusDesc）在 Converter 内以方法承载，枚举 ↔ 码转换显式表达（`expression` / `fromCode`），不做隐式约定。
- 外部服务契约（未来 `xxx-api` / client）：`外部 Dto ↔ Do` 的防腐转换收敛在 `infrastructure/client` 内完成。

### 4.6 领域对象规范

1. 命名 `XxxDo`，位于 `domain/model/`；可变 class（lombok `@Data`），字段对应业务列。
2. 允许承载领域枚举（如 `OrderStatus` / `MerchantStatus`）与领域常量（如金额上限、超管用户名）；**不含行为方法、不含静态工厂、不含仓储依赖**。
3. 业务规则（字段校验、默认值归一化、单号生成、状态迁移合法性、查重与撞键口径）**全部在 `domain/service` 实现**；领域对象只承载数据。
4. 状态字段只能由领域服务修改（app / adapter / infra 不得直接改 status）；domain/service 内以业务方法（register / update / audit / toggleStatus 等）封装"校验 + 迁移 + 落库"。
5. `id` 与 `createdAt` / `updatedAt` 为持久化侧字段：写侧由 infra converter ignore，读侧由 `toDo` 注入。
6. 层间转换一律通过 converter（MapStruct），不得在 service / controller 手写字段拷贝。

### 4.7 分层守护与测试

- **ArchUnit 四层依赖规则**（各服务 `architecture/ArchitectureTest`，已生效）：domain 不依赖 adapter / app / infrastructure；app 不依赖 adapter（含 `adapter/dto` / `adapter/vo`——**Dto / Vo 不出 adapter**）与 infrastructure；adapter 不依赖 infrastructure；infrastructure 不依赖 adapter / app。

- 领域服务测试（`domain/service/impl/*Test`）：mock 仓储，覆盖全部业务规则（校验 / 默认值 / 单号生成 / 状态迁移 / 非法迁移 / 查重口径）——规则测试的唯一守护点，领域对象（数据载体）不单独测试。
- app 测试：mock 领域服务、使用真实 converter，断言 Cmd→Do 转换与委托。
- adapter 测试：web 层 MockMvc / Dubbo 实现直调，断言协议适配与错误码映射。

### 4.8 Dubbo 规范

- 服务间调用**唯一通道是 Dubbo**：提供方在 `adapter/rpc/` 实现 api 模块接口（`@DubboService`）→ 调 app；消费方在 `infrastructure/client/` 封装（`@DubboReference` + 防腐转换，实现 domain 的 gateway 接口）→ app 只调 domain 的 gateway 接口，不直接 import client。
- 超时 / 重试 / 版本号等 `@DubboReference` 属性收敛在 `client/` 统一配置，禁止散落业务代码。
- 注册中心选型待定案（Nacos / ZooKeeper）；注册地址等环境配置一律 `${ENV_VAR}` 占位。
- 当前无跨服务调用点：gateway 接口与 client 封装在第一条真实需求出现时建立（YAGNI）。

## 5. 后端硬规则（红线）

1. **禁连数据库**。DDL 与数据操作由用户手动执行；Agent 只能改 `backend/sql/` 下的 SQL 文件，改完提示用户执行 `bash backend/sql/verify_schema.sh` 校验。
2. **状态变更只能由领域服务执行**：app / adapter / infra 不得直接改 `status` 字段；领域服务内完成校验与迁移后再落库。
3. **写操作必须幂等**。业务表必须有业务唯一键（`uk_`）；单笔写路径「先查后写 + `DuplicateKeyException` 兜底」；幂等键语义按各服务 §6。
4. **错误码先登记后使用**：新码先登记 `docs/error-codes.md`，再在对应服务实现 `ErrorCode` 接口；pay-common 只保留 1xxx。
5. **配置安全**：`application.yml` 不设默认 active profile；敏感配置 `${ENV_VAR}` 占位。
6. **类名不改**：重命名类 / 表 / URL 属架构动作，需用户拍板。
7. **遵循范式**：新代码严格按 §4 分层范式落地；模仿同层已有代码优先于发明新写法。

## 6. 各模块速查与红线

### 6.1 pay-parent — 版本母版

纯父 POM：只负责版本管理与全局编译配置，无 `<modules>`，不含业务代码。`${revision}` + flatten 为全仓版本单点；dependencyManagement 只管第三方 BOM 与显式版本，**不托管内部构件**。红线：不写 `<modules>`、不塞业务依赖；结构性修改先经用户拍板，再更新本文档相应章节。

### 6.2 pay-common — 公共件

全部后端服务的公共依赖，改动影响所有下游。

- **进**：`ApiResponse` / `PageResponse` / `PageRequest`；`BusinessException` / `SystemException`；`ErrorCode` 接口 + `CommonErrorCode`（仅 1xxx）；`GlobalExceptionHandler`（通用兜底，无 `@Order`，服务专属 advice 天然优先）；`IpUtils` 等无业务概念的工具。
- **禁进**：任何业务错误码（2xxx / 3xxx / 7xxx…）、领域枚举、Mapper / Entity、渠道 SDK、任何业务概念。
- 分页载体：`PageResult<T>`（领域/应用层）与 `Page`（对外视图）、`PageRequest`、`PageResponse` 均在 pay-common `page` / `response` 包，三服务直接复用。
- 改公共 API（签名 / 语义）前评估三个下游服务影响面并同步适配；compile scope 的 web / validation 依赖勿随意增删。

### 6.3 pay-order-service — 订单服务

- 库 `pay_order`：`t_order`（订单，单表承载全部字段与状态机）、`t_channel_callback`（表保留、代码未接入）。错误码 3xxx。
- 端点见 §3；无商户侧分页端点、无回调端点、无鉴权。
- 领域：`domain/model/OrderDo.java`（数据载体，P 前缀单号与状态默认值由 `domain/service/impl/OrderServiceImpl` 创建时赋值）。
- 代付 / 退款已整域删除：`OrderType` 值 2/3、`OrderStatus` 退款态与 `refund_amount` 列、T/R 单号前缀、4xxx/5xxx 码段均为预留；恢复时按独立表模式重新设计，不复活旧代码。
- 红线：
  - 单表口径：读写与分页都是单表操作；幂等键 `uk_order_no` + `uk_merchant_out_trade`。
  - 创建查重与撞键口径：创建前按 (merchantNo, outTradeNo) 预检，商户单号重复 → 3003 整单失败；平台单号撞 `uk_order_no` → SystemException，**无换号重试、无载荷重放语义**（旧方案已废弃，不再恢复）。
  - 批量创建原子：单事务逐单校验 + 落库，任一失败整批回滚；同批必须同一商户；批量不做重放。
  - 状态迁移只走 `Order` 行为方法；恢复状态推进入口（回调 / 运维）时按 §4.5 行锁 + 终态幂等模式。
  - ArchUnit 四条在本模块 `architecture/ArchitectureTest`。

### 6.4 pay-merchant-service — 商户服务

- 库 `pay_merchant`：`t_merchant`、`t_merchant_key_pair` 已接代码；`t_app_channel_config` / `t_app_channel_config_secret` DDL 已备、代码未落地（应用渠道配置为后续领域）。
- 端点见 §3（含密钥下载）；错误码 2xxx；对外契约：`pay-merchant-api`（MerchantApi：page / create / update / audit / toggleStatus / detail；私钥内容不进契约，仅 detail 返回公钥摘要）；领域：`domain/model/MerchantDo.java`。
- 红线：
  - 密钥类字段按 §7 平台侧加密后存储；明文密钥禁止进日志、响应 DTO 与异常消息。
  - 审核 / 启停等状态迁移走 `Merchant` 行为方法，禁止直改 status。
  - `merchant_no` 是全局商户标识（订单等域以其为隔离键），语义与生成规则改动需用户拍板。
- **创建 / 更新必须走审核流**：先落变更流水表 `t_merchant_change_request`（待审核），审核通过后由领域服务生效到 `t_merchant`（创建 = 登记商户并生成编号 + 密钥对；更新 = 应用变更内容）；同一商户同时只允许一条待审核流水（重复提交 2006）。变更流水号 C 前缀，错误码 2004-2006。

### 6.5 pay-user-service — 用户服务

- 库 `pay_user`：`t_admin_user`（管理端用户）、`t_user`（普通用户，v1 无密码列，登录后续迭代）。两类用户分表、分域、分端点，互不混用。
- 错误码 7xxx（7001-7003 管理端、7101 普通用户）；BCrypt `PasswordEncoder`（spring-security-crypto）已就位。
- 红线：
  - 密码只存 BCrypt 哈希，禁止明文 / 可逆存储；重置密码走专属 DTO 与行为方法。
  - 用户名 `admin` 为超级管理员，业务上不可禁用（7003）。
  - 两域实体 / 仓储 / DTO 各自成套（`AdminUser*` 与 `CustomerUser*`），禁止互相引用、禁止合并。
  - 领域：`domain/model/` 下 AdminUser 与 CustomerUser 各自成套。

## 7. 数据库建表规范（硬性规则，所有表必须遵守）

1. 表名以 `t_` 开头。
2. 主键 `id`，BIGINT，自增。
3. 每表至少一个业务唯一索引，`uk_` 前缀；普通索引用 `idx_` 前缀。
4. 最后三个字段必须是 `created_at`、`updated_at`、`deleted_at`（DATETIME）：前两者 NOT NULL DEFAULT CURRENT_TIMESTAMP（updated_at 额外 ON UPDATE CURRENT_TIMESTAMP）；`deleted_at` NULL DEFAULT NULL（软删标记）。
5. 每个字段必须写 COMMENT，表必须写表级 COMMENT。
6. 类型 / 开关字段用 TINYINT，状态字段用 INT。
7. NOT NULL 字段必须有默认值；业务时间字段（如 pay_time）允许 NULL DEFAULT NULL，NULL 表示尚未发生。

附加约定：

- 金额一律 BIGINT，单位：分。
- 密钥 / 私钥列 VARCHAR(512)，平台侧加密后存储。
- 单号列长度：平台单号 VARCHAR(50)，商户单号 / 渠道单号 VARCHAR(64)。
- 微服务拆库：一个服务一个库、一个 SQL 文件（含 CREATE DATABASE IF NOT EXISTS + USE）。
- 商户未传 out_trade_no 时平台代生成，必须保证全局唯一，防止撞 `uk_merchant_out_trade`。
- 订单域为单表模式（单表 `t_order`）；代付 / 退款恢复时按独立表模式（`t_payout_order` / `t_refund_order` 各带本域状态机与唯一键）。
- 建表后校验：`bash backend/sql/verify_schema.sh`（临时库灌入 + SHOW CREATE TABLE 抽查；MySQL 操作由用户手动执行）。

## 8. 构建与验证

Maven：`~/tools/apache-maven-3.10/libexec/bin/mvn`，JDK 21。构建顺序 parent → common → 各 `xxx-api` → 各 `xxx-service`（api 模块建立后）：

```bash
bash backend/scripts/build-all.sh                    # 全仓构建（按依赖序串联）
cd backend/pay-order/pay-order-service && mvn -q test   # 单模块测试（其余服务同理，路径 backend/pay-xxx/pay-xxx-service）
bash backend/sql/verify_schema.sh                    # DDL 校验（MySQL 操作由用户手动执行）
```

服务模块路径：`backend/pay-xxx/pay-xxx-service`（2026-11-29 目录迁移完成）。

CI（`.github/workflows/ci.yml`）：pay-parent 安装 + pay-common / pay-order-service 的 `spotless:check` + `mvn verify`。**merchant / user 服务未纳入 CI**，其改动需本地 `mvn test` 自证。

## 9. pom 修改边界

- `pay-parent` 保持单一职责：版本管理（`${revision}` + dependencyManagement）与全局编译配置，禁止塞业务依赖；结构性修改先经用户拍板，再更新本文档相应章节。
- `pay-common` 改动 = 全部下游影响，先评估再动。
- 各业务服务 pom：内部依赖版本一律 `${revision}`；surefire 锁定 3.2.5（JDK21 兼容，勿升 3.6.0）。
- 分组目录已迁移（2026-11-29）：各服务模块 pom 的 `<relativePath>` 为 `../../pay-parent/pom.xml`，`backend/scripts/build-all.sh` 与 `.github/workflows/ci.yml` 路径已同步；分组目录本身不放聚合 POM。

## 10. 已知缺口（如实登记，不改变现状）

- **全部服务当前无请求鉴权**：商户 HMAC 签名方案待重新落地（既定方案要点见 §3 注）；管理端统一鉴权方案未定案。
- 回调链路（回调端点 + ingest 服务）已移除，`t_channel_callback` 表保留；恢复时按 §4.2 行锁 + 终态幂等模式重新设计。
- CI 未覆盖 merchant / user 服务。
- merchant / user 服务的 `application.yml` 仍设 `active: dev`，违反 §5-5，待修正。
- Dubbo 实现未接入：pay-merchant-api 契约已建但无 `@DubboService` 实现（待 Dubbo 版本与注册中心选型定案）；pay-order-api / pay-user-api 未建（§4.3 / §11，无调用点不预建）。
- **命名规范（Dto / Do / Po / Vo 后缀）的代码迁移已于 2026-11-29 完成**（三个服务全量类重命名 + Vo 归位 `adapter/vo/`）。**待执行的剩余项**：adapter 入参改 record、新增 app 层 `XxxCmd`、MapStruct → MapStructPlus、converter 职责归位（Dto↔Cmd 在 adapter，Cmd→Do 委托工厂在 app，Do→Vo 在 adapter）——完成后 ArchUnit 收紧为「Dto / Vo 不出 adapter」。

## 11. 新服务开工流程

1. 登记：错误码段（`docs/error-codes.md`）→ 需共享的版本 / BOM 进 pay-parent（`${revision}`）。
2. 建模块：在分组目录 `backend/pay-xxx/` 下建 `pay-xxx-api`（Dubbo 接口 + DTO，纯 POJO，§4.3）与 `pay-xxx-service`（adapter / app / domain / infrastructure 四层包，§4.1）；存量服务的分组目录归位已于 2026-11-29 完成。
3. 分层守护：`architecture/ArchitectureTest` 按 §4.7 依赖规则编写。
4. 数据：按 §7 建库 SQL → 用户执行 `verify_schema.sh` → repositoryImpl 按 §4.1 落地。
5. 消费外部服务：只依赖对方 `xxx-api` 模块，封装收敛在 `infrastructure/client/`，实现 domain 的 gateway 接口（§4.8）。
