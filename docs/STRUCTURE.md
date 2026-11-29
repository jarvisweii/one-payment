# one-payment 项目结构分析：现状盘点、差距与迁移路径

> 分析基准日：2026-10-21。分析对象为当前工作区实际文件状态（未连库、未改动任何代码 / SQL / pom）。
> 文风约定：结论先行，每条给证据（文件路径）；"完美优雅"的判断全部落到可执行动作；开放决策标注 **[待用户拍板]**。
> 命名口径：历史章节（§2 基线分析、§4 已执行步骤、§5 执行记录与变更条目）保留其当时用词（PaymentOrder / 代收 / payment 等）作为演进记录，不回改；当前命名权威为 live 代码 + 执行记录 #27（订单 / Order / t_order）。

---

## 1. 现状盘点

### 1.1 模块清单与依赖关系

```
backend/                                  ← 后端根目录（2026-11-29 目录结构调整：后端内容统一收拢）
pay-parent (pom)                          ← 纯版本管理父 POM，无 <modules>，版本由 <revision> 统一
   ↑ <parent> 继承
   ├── pay-common (jar)                    ← 响应包装 / 错误码 / 异常 / 分页 / 工具
   │      ↑ dependency（${revision} 统一版本）
   │      └── pay-order-service (jar)      ← 订单服务（当前唯一业务服务）
   ├── sql/（非 Maven 模块）                ← pay_order / pay_merchant 两库 DDL + 约定
   └── scripts/（非 Maven 模块）            ← build-all.sh 全仓构建脚本

frontend/（非 Maven 模块）                  ← 管理端前端（React 18 + TS + Vite + Ant Design 5，内置 mock）
docs/（根目录）                             ← 结构定案与错误码分配文档
```

- `pay-parent/pom.xml`：Boot 3.2.5 / SC 2023.0.1 / SCA 2023.0.1.0 / MyBatis-Plus 3.5.7 / MapStruct 1.5.5.Final / Lombok 1.18.32，Java 21；project version 由 `<revision>1.0.0-SNAPSHOT</revision>` 统一管理（flatten 插件在 install/deploy 时还原为字面版本）；dependencyManagement 只管第三方 BOM 与显式版本，**明确注释"不写 `<modules>`"**，且不托管内部构件（`com.onepay` 构件不在父 POM dependencyManagement 中）。
- `pay-order-service/pom.xml`：parent/project 版本与 pay-common 依赖均写 `${revision}`，版本单点维护。
- `pay-common/pom.xml`：继承 pay-parent，直接依赖 `spring-boot-starter-web` + `starter-validation`（compile scope）——这是为了 ApiResponse / GlobalExceptionHandler / PageRequest 的注解需要。
- `frontend/`（非 Maven 模块）：管理端前端独立运行（`npm install && npm run dev`），mock 数据在内存中，不依赖后端。
- 根目录无聚合 POM；跨模块构建由 `backend/scripts/build-all.sh` 按依赖序串联。`README.md` / `AGENTS.md` 已反映真实结构、构建命令与前端说明。

### 1.2 包结构树（pay-order-service 实际现状）

```
com.onepay.order
├── OrderApplication.java
├── controller/
│   ├── OrderController.java            @RequestMapping("/api/v1/orders")：创建/批量/单查/分页
│   ├── CallbackController.java          /api/v1/callbacks 渠道回调入口
│   └── MerchantContext.java            认证商户 ThreadLocal（require/clear）
├── converter/
│   ├── OrderEntityConverter.java       领域模型 ↔ 持久化实体（MapStruct）
│   └── OrderDtoConverter.java          请求 DTO → 领域、实体 → 查询 DTO（MapStruct）
├── dto/{OrderCreateReqDTO, OrderCreateRespDTO, OrderBatchCreateReqDTO, OrderBatchCreateRespDTO, OrderQueryRespDTO, ChannelCallbackReqDTO, ChannelCallbackRespDTO}.java
├── service/
│   ├── OrderService.java               订单域契约（创建/批量/单查/分页/状态推进）
│   ├── ChannelCallbackService.java     回调事实落库 + 分发
│   ├── OrderNoGenerator.java           单号生成器（P/T/R/C 前缀）
│   ├── impl/{OrderServiceImpl, ChannelCallbackServiceImpl}.java
│   ├── tx/OrderTxService.java          回调业务推进的事务边界
│   └── domain/Order.java               充血聚合根（静态工厂 create/restore，禁 setter）
├── persistence/
│   ├── entity/{OrderEntity, ChannelCallbackEntity}.java
│   ├── mapper/{OrderMapper, ChannelCallbackMapper}.java
│   └── repository/{OrderRepository, ChannelCallbackRepository, impl/OrderRepositoryImpl, impl/ChannelCallbackRepositoryImpl}.java
├── common/enums/{OrderStatus, OrderType, OrderErrorCode, CallbackProcessStatus}.java
├── config/MybatisPlusConfig.java       分页插件等
└── config/security/{SignatureAuthFilter, MerchantCredentialProperties}.java
```

pay-common（`com.onepay.common`）：
```
├── response/{ApiResponse, PageResponse}    request/PageRequest
├── exception/{ErrorCode, CommonErrorCode, BusinessException, SystemException, GlobalExceptionHandler}
└── util/IpUtils
```

测试（pay-order-service 89 个 `@Test` + 4 个 `@ArchTest`；pay-common 9 个 `@Test`；合计 102）：
| 文件 | 用例数 | 覆盖对象 |
|---|---|---|
| `pay-order-service/src/test/.../service/domain/OrderTest.java` | 15 | 领域校验/状态迁移 |
| `.../service/impl/OrderServiceTest.java` | 23 | service 编排（mock Repository） |
| `.../service/impl/ChannelCallbackServiceImplTest.java` | 8 | 回调落库/分发/失败口径 |
| `.../converter/OrderEntityConverterTest.java` | 7 | 实体↔领域转换 |
| `.../converter/OrderDtoConverterTest.java` | 5 | DTO 转换 |
| `.../controller/OrderControllerTest.java` | 14 | 订单 Web 层 |
| `.../controller/CallbackControllerTest.java` | 2 | 回调 Web 层 |
| `.../config/security/SignatureAuthFilterTest.java` | 7 | 签名鉴权 |
| `.../dto/OrderCreateReqDTOTest.java` | 5 | 创建 DTO 校验 |
| `.../dto/OrderBatchCreateReqDTOTest.java` | 3 | 批量 DTO 校验 |
| `.../architecture/ArchitectureTest.java` | 4 (`@ArchTest`) | 分层守护 |
| `pay-common/src/test/.../PageResponseTest.java` | 5 | 公共分页响应 |
| `pay-common/src/test/.../PageRequestTest.java` | 4 | 公共分页请求 |

模块合计：pay-order-service 93（89 `@Test` + 4 ArchUnit），pay-common 9，全仓 102。

### 1.3 已确立的范式（做对了的部分，值得肯定并固化）

1. **分层清晰且职责干净**：controller 只做绑定/组装（`OrderController` 127 行，含商户隔离薄适配）；service 只编排不载规则（`OrderServiceImpl` 243 行，`@Transactional(rollbackFor)`）；业务规则全部在 `Order` 行为方法里（`markPaid`/`markPayFailed`/`close` 等前置校验 + 抛 `BusinessException`）。这是教科书级的 MVC + 充血模型落地，MODEL.md 把它写成了可复制的模板，**这套范式本身就是"完美优雅"的雏形**。
2. **仓储模式正确**：`persistence/repository/OrderRepository` 接口 + Impl 封装 Mapper 细节，service 依赖接口——为后续换存储/加缓存留了缝。
3. **MapStruct 双转换器纪律**：领域模型无 setter/无公共构造器，目标为领域模型的方向强制委托 `create`/`restore` 静态工厂，实体侧 id/审计列显式 ignore（MODEL.md"充血模型映射铁律"）。这条铁律写进了约定并有 12 个转换器测试守护，非常扎实。
4. **SQL 设计成熟**：`sql/pay_order.sql` 两表（`t_order` / `t_channel_callback`）注释完整、唯一键/索引命名规范（`uk_`/`idx_`）、金额 BIGINT 分、统一审计三列；`sql/pay_merchant.sql` 中 `t_app_channel_config` 与 `_secret` 拆表降低密钥泄漏面，是安全意识到位的设计。`sql/CONVENTIONS.md` 把硬性规则固化。
5. **库先行拆分**：pay_order / pay_merchant 两库已按"一个服务一个库一个 SQL 文件"拆好（CONVENTIONS.md"微服务拆库"条），为服务拆分提前铺了路。
6. **踩坑沉淀进代码**：surefire 3.6.0 的 JDK21 问题在两个模块 pom 里都注释并锁定 3.2.5——坑位知识没有丢。

---

## 2. 问题清单（现象 → 为什么不够优雅 → 影响）

### a) 模块间依赖治理：内部构件版本号硬编码 + 无聚合 POM

**现象**
- `pay-order-service/pom.xml:22` 依赖 pay-common 显式写 `1.0.0-SNAPSHOT`；父 POM 既不托管内部构件，又被约定禁改。
- 根目录无 `pom.xml`，无任何 `<modules>` 聚合。

**为什么不够优雅**
- 内部快照版本出现在两个文件（common 自己的 pom + order-service 的引用处），升版本要改 N 处。这是 Maven 多模块的已知痛点，标准解法有二：① 父 POM 托管内部构件（被"禁改父 POM"堵死）；② **CI Friendly Versions（`${revision}`）+ flatten-maven-plugin**，所有模块统一 `${revision}`，一处改版本。当前两者都没用，靠手写 SNAPSHOT 维持。
- 无聚合 POM 意味着：跨模块重构（如改 pay-common 接口 + order-service 适配）无法一条 `mvn -pl ... -am test` 完成；IDE 之外没有"整个仓库一次编译"的入口。

**聚合 POM `<modules>` 利弊分析**（用户此前明确不要根 POM 聚合，此处按利弊摆事实，尊重原决策）

| | 利 | 弊 |
|---|---|---|
| 根聚合 POM | 一条命令全仓 build/test；`-pl pay-order-service -am` 精准构建依赖链；CI 只需 `mvn verify` 一个入口 | 根 POM 容易被塞进依赖管理变成"第二父 POM"，职责膨胀；与 pay-parent 产生两个"上级"的心智负担；模块必须物理上位于聚合器目录之下（现状已满足）；改父 POM 的既有决策被推翻 |
| 不聚合（现状） | 模块完全独立，可各自发版、各自进独立仓库；pay-parent 保持纯版本管理单一职责；避免根 POM 职责漂移 | 每条 mvn 命令要 cd 进模块；跨模块验证靠手工串联；CI 脚本要写模块编排逻辑；IDE 能补但命令行体验断裂 |

**推荐**：维持"不聚合"的决策**暂时不动**（当前仅 2 个模块，编排成本低，收益不足以推翻既有决策），但做两件事补救：
1. **改用 `${revision}` 机制**：父 POM 定义 `<revision>1.0.0-SNAPSHOT</revision>`，各模块 `<parent><version>${revision}</version></parent>`、`<dependency>` 内部引用也用 `${revision}`，配 flatten-maven-plugin。这需要改父 POM —— **[待用户拍板]**（与"父 POM 禁改"冲突；若坚持禁改，则接受版本号双处维护，在 CONVENTIONS.md 里明文记录"改版本需同步 N 处"作为已知代价）。
2. 写一个 10 行的 `scripts/build-all.sh`（按依赖序：common → order-service），零侵入解决"一条命令全仓构建"，不动任何 POM。

### b) 包结构对称性：`service/domain/` vs MODEL.md 的 `model/`

**现象**
- MODEL.md 多处写 `model/`："分层…`model/`：充血领域实体"、"以 `model/PaymentOrder.java` 为模板"。
- 现实是 `service/domain/PaymentOrder.java`（用户手工移动后的位置），测试也在 `.../order/model/PaymentOrderTest.java`——**测试包名还是旧位置，生产代码已搬家，测试没跟**。

**为什么不够优雅**
- 约定文档与现实漂移的代价是复利式的：MODEL.md 自称"后续服务样板"，第二个服务照它落地就会把领域模型放回 `model/`，两个服务结构分叉。
- 测试包与生产包不同步（`order.model.PaymentOrderTest` 测 `order.service.domain.PaymentOrder`）虽不影响编译，但结构语义已经错位。

**定案与迁移影响（二选一）**
- **方案一（推荐）：以现状 `service/domain/` 为准，改 MODEL.md**。理由：领域模型物理上靠近使用它的 service，`service/domain/` 表达"订单服务自己的领域"更准确，多服务后不存在跨服务共享领域模型的需求（各服务领域各自演化），`model/` 这个顶层通用包名反而暗示可被随意引用。迁移影响：仅改 MODEL.md 文字 + 把 `PaymentOrderTest` 移到 `service/domain/` 包（一个文件 move + 改 package 行），零风险。
- 方案二：改回 `model/`，迁 `PaymentOrder.java` + 两处 import + 测试包。改动同样小，但等于推翻用户刚做的移动。
- **推荐方案一**，**[待用户拍板]** 仅在确认"`service/domain/` 是长期定案而非临时位置"后执行。

### c) `controller/admin/` 空目录（YAGNI）

**现象**：`pay-order-service/.../controller/admin/` 存在但 0 文件（`ls` 确认）。

**为什么不够优雅**：空目录是"预测性结构"。问题在于：① git 根本不追踪空目录，它只活在本地磁盘和 IDEA 里，新人 clone 后看到的结构不一致；② admin 后台的需求形态（鉴权方式、是否独立应用、接口风格）未定，提前留位锁死了 `/admin/v1/...` 的 URL 想法；③ 违背 YAGNI——加目录的成本是零（需要时 mkdir 即可），而空壳的成本是持续的语义误导。

**影响**：低，但属于零成本可除的熵。**推荐：删除**（本地 rmdir 即可，git 无感知）。将来 admin 接口落地时，届时再按真实需求决定是 `controller/admin/` 还是独立 `pay-admin-service`。可立即执行。

### d) 单服务内多领域混居：refund / payout / callback 三表"半接入"

**现象**
- `persistence/entity/` 与 `persistence/mapper/` 已建 RefundOrder、PayoutOrder、ChannelCallback 四表全套（对应 `sql/pay_order.sql`），但 `service/domain/` 只有 PaymentOrder 一个领域模型，service/controller/converter/repository 均缺。即：**持久化层先行铺满，领域层只有一个领域**。
- 现有代码按"每层一目录"组织（`persistence/entity/*` 四个实体并排，`persistence/mapper/*` 四个 Mapper 并排）。

**为什么不够优雅**
- 当前 4 表 × 层级并排在"只做支付单"时尚可，但 refund/payout/callback 的状态机、枚举（退款 3 态、代付 6 态含审核/风控，与支付 7 态完全不同）、回调路由逻辑一旦铺开，按层并排的包会迅速膨胀为"每个目录里堆 N 个领域的文件"，任何一个领域的改动要在 4+ 个目录间跳转。
- 且 `OrderStatus` 目前只有支付单的 7 态，却住在 `common/enums/`（订单服务的"公共"包）——新领域进来自用各自的枚举时，`common/enums/` 会变成"谁的枚举都在里面"。

**按领域一目录 vs 按层一目录对比**

| | 按层一目录（现状） | 按领域一目录（推荐） |
|---|---|---|
| 小服务（1-2 领域） | 直观，文件少 | 目录开销 > 收益 |
| 多领域（本服务 4 领域且将持续增长） | 单目录文件数线性膨胀；跨目录追一个领域 | 一个领域一目录，改退款只碰 `refund/`；领域边界即包边界，天然防串（refund 服务类引不到 payout 的内部类，除非显式跨包） |
| 与微服务拆分的衔接 | 拆服务时按层捞文件，容易漏 | 拆服务 = 整目录搬走 |

**推荐**：订单服务按领域重组，领域内再分层（与 MODEL.md 的分层范式兼容，只是多套一层领域壳）：

```
com.onepay.order
├── payment/           支付单领域（现状 PaymentOrder 全套迁入）
│   ├── controller/  service/  domain/  persistence/(entity|mapper|converter|repository)
├── refund/            退款单领域（领域模型+服务按需补，entity/mapper 已有）
├── payout/            代付领域（同上）
├── callback/          渠道回调流水（落库+重试处理）
└── common/            订单服务内部共享（enums 归入各领域后，这里只剩真正的公共件）
```

**注意**：这是方向性定案，**[待用户拍板]** 后再动手；且建议**不立刻大迁移**——refund/payout 领域模型尚未开工，可先定结构、等 refund 开工时把四表全套按新结构落（payment 领域是否随迁，见第 4 节"需要决策"项）。

### e) pay-common 内容边界：错误码混居 + 全局异常处理器的归属

**现象**
- `ErrorCode.java` 同文件混有 1xxx 通用码（PARAM_ERROR/SYSTEM_ERROR）与 3xxx 订单码（3001-3004）。枚举注释自己写着"1xxx 通用，3xxx 订单"。
- `GlobalExceptionHandler`（`@RestControllerAdvice`）放在 pay-common，每个引 pay-common 的 web 服务自动获得同一套异常处理。

**为什么不够优雅 + 多服务后的错误码治理**
- **错误码**：单服务时无感；第二个服务（merchant）加错误码时只有两条路——往 pay-common 的枚举里继续加（所有服务的错误码注册表被一个模块垄断，且 order-service 的 jar 里永远带着商户的错误码枚举，语义污染）或各服务自定义（那 common 里的 3xxx 就是历史包袱）。
- **两种治理模式**：
  - *全局唯一码段分配*：约定"1xxx 通用、2xxx 商户、3xxx 订单、4xxx 代付…"，各服务只实现自己段位的枚举（实现 `ErrorCode` 接口），pay-common 只保留 1xxx + 接口定义。优点：对外错误码全局可读、排障不查表；缺点：码段是稀缺资源，需要文档登记，跨服务协调成本随服务数增长。
  - *各服务自持*：完全独立编号。优点：零协调；缺点：同一平台对外错误码可能撞号，客户端无法按 code 分派。
  - **推荐：全局唯一码段 + 各服务自持实现**（折中方案）：pay-common 定义 `interface ErrorCode { int getCode(); String getMessage(); }` + 通用码枚举 `CommonErrorCode(1xxx)`；各服务在自己包里定义 `OrderErrorCode(3xxx)`、`MerchantErrorCode(2xxx)` 等实现接口。现有 3001-3004 迁到 order-service。API 语义不变（code/message 结构不动），影响面：ErrorCode 引用方的 import 改名 + 枚举搬家，一次可编译验证的改动。
- **GlobalExceptionHandler 放公共模块的合理性**：当前实现（BusinessException/参数校验/SystemException/兜底）是真正通用的，放 common 合理，**不需要每个服务自带 advice**。但要预留个性化缝：服务特有异常（如渠道回调验签失败→特定错误码）应在服务内再建一个 `@RestControllerAdvice` 处理专属异常，通用兜底继续走 common 的。风险点要记录：common 的 advice 是无 `@Order` 的兜底，Spring 对更具体的异常匹配优先，服务级 advice 天然优先命中，机制上安全。
- 顺带发现：`application-dev.yml` 的 `logging.level` 写的是 `com.onepay.order.infrastructure.dao.mapper` —— 该包**不存在**（实际是 `com.onepay.order.persistence.mapper`）。日志配置静默失效，SQL debug 日志没开。这是文档/配置漂移的又一实例，建议一并修（改一行 yml，可立即执行）。

### f) 缺失的工程件

| 缺失 | 现象证据 | 为什么不够优雅 → 影响 | 建议 |
|---|---|---|---|
| CI | 根目录无 `.github/`、无任何流水线文件；AGENTS.md 也写"No CI configuration" | 46 个测试没有任何自动执行入口，回归靠自觉 | 最小起步：GitHub Actions 单文件，矩阵 JDK21，`mvn verify`（不聚合则按依赖序跑两模块）。可立即执行，零代码风险 |
| 配置管理约定 | `application.yml` 默认 `profiles.active: dev`，dev 里是本地 root 空密码 | 默认激活 dev 意味着忘带 profile 的部署会带本地配置上生产；无 `application-prod.yml` 模板与"哪些 key 必须外部化"清单 | 约定：`application.yml` 只放无环境差异项，**不设默认 active**（启动显式 `--spring.profiles.active=`）；敏感项一律 `${ENV:}` 占位。文档级改动，可立即执行 |
| 代码质量门禁 | 两模块 pom 无 checkstyle/spotless/pmd 插件 | MODEL.md 的规范（禁 setter、禁裸 new）只有 code review 兜底 | 引入 spotless（import 顺序+格式）起步即可，checkstyle 规则集可后补。低风险，[待用户拍板]（涉及改各模块 pom，父 POM pluginManagement 若托管则触"禁改父 POM"） |
| 架构测试 | 无 ArchUnit 类 | MODEL.md 的分层铁律（service 不得碰 Mapper、领域模型不碰 repository）无自动守护，规范会随人事流动失效 | pay-order-service test 依赖加 archunit-junit5，先写 3 条：domain 不依赖 persistence/controller；service 只依赖 repository 接口不依赖 mapper；controller 不依赖 mapper。低风险 |
| 测试金字塔评估 | 见附录 A | — | — |
| API 文档约定 | 无 springdoc 依赖；`PaymentOrderController` 无任何 OpenAPI 注解 | 对外支付 API 无契约文档，联调靠读代码 | 引入 springdoc-openapi-starter-webmvc-ui（版本可加入父 POM 管理，触禁改则直接写版本号），DTO 加注解。低风险 |

另有一处文档级缺失：根 `AGENTS.md` 仍描述"仓库只有 README 和 LICENSE，无源码"——与现状完全不符，新协作者（包括 AI 助手）读到的是错误地图。**推荐立即重写或至少改为指向本目录 docs/**。可立即执行。

### g) 微服务演进考量：库已分、服务未拆

**现象**
- `sql/pay_merchant.sql` 三表（t_merchant / t_app_channel_config / t_app_channel_config_secret）与注释"主数据归商户服务管辖"已就位，但无 `pay-merchant-service` 模块。
- `t_payment_order.merchant_id` 订单侧只存 ID；订单业务迟早需要商户名称/状态/应用渠道配置（如校验商户可用、取渠道参数）。

**为什么需要现在想清楚**
- 拆分时机可以等，但**依赖方向的抽象不能等**：若订单服务直接为 pay_merchant 库建第二个数据源/第二个 MapperScan（技术上 MyBatis-Plus 支持多数据源），将来拆 merchant-service 时要拔掉直连、改造所有调用点——这是最容易烂尾的演化路径。

**推荐：防腐层接口 + 编排层隔离，禁止订单服务直连商户库**
1. 订单服务内定义**端口接口**（如 `MerchantGateway`，方法仅限业务所需：`getMerchant(id)`、`getAppChannelConfig(merchantId, channel)`），放在 `order` 包根或 `order/gateway/`；persistence 层禁止出现商户库的 Entity/Mapper（可由 ArchUnit 守护，同 f 项）。
2. 现阶段（同 JVM 没有第二服务时）**不实现 Gateway**——YAGNI：订单服务当前没有查商户的真实调用点，接口先不建；第一条真实需求（如下单要校验商户状态）出现时，提供 `LocalMerchantGateway` 直接走本地查询或缓存，实现类可暂时直查商户库但**必须收敛在这一个类里**。
3. 拆出 pay-merchant-service 后，把 `LocalMerchantGateway` 实现替换为 HTTP/RPC 客户端实现，订单服务其余代码零改动。
4. **pay-common 复用策略**：ApiResponse/异常体系/分页天然跨服务复用，维持现依赖方式即可；但不要往 pay-common 塞任何业务概念（错误码治理见 e 项的接口化改造是前提）。若未来多服务对 common 的依赖出现发散（某服务不需要 web 依赖），再考虑拆 `pay-common-web`，现在不做。

**结论**：当前不需要任何代码动作，需要的是把"Gateway 防腐层"写进 MODEL.md 或本目录 docs 的架构约定，防止未来需求压力下走直连捷径。可立即执行（纯文档）。

---

## 3. 目标结构（推荐终态）

### 3.1 pay-order-service（当前实际结构；域拆分仅作未来预留）

```
pay-order-service/src/main/java/com/onepay/order/
├── OrderApplication.java
├── controller/                 订单 HTTP 入口：创建/批量/单查/分页 + 渠道回调
│   ├── OrderController.java
│   ├── CallbackController.java
│   └── MerchantContext.java
├── converter/                  OrderEntityConverter / OrderDtoConverter（跨层映射中立地）
├── dto/                        HTTP 契约：Order* 与 ChannelCallback* DTO
├── service/
│   ├── OrderService.java + impl/OrderServiceImpl.java     订单域编排
│   ├── ChannelCallbackService.java + impl/                回调落库 + 分发
│   ├── OrderNoGenerator.java                              单号生成（P/T/R/C 前缀）
│   ├── tx/OrderTxService.java                             回调业务推进事务边界
│   └── domain/Order.java                                  充血聚合根
├── persistence/                OrderEntity / OrderMapper / OrderRepository（单表 t_order）
├── common/enums/               OrderStatus / OrderType / OrderErrorCode / CallbackProcessStatus
├── config/                     MybatisPlusConfig + config/security/
└── gateway/                    【未来预留】跨服务防腐层接口（MerchantGateway 等，当前无实现）
```

- **单一订单域**：`t_order` 单表承载订单全生命周期，无 payout/refund 代码与表。
- **仅作未来预留**（当前不建目录、不建表）：`OrderType.PAYOUT(2)/REFUND(3)`、T/R 单号前缀、`t_payout_order`/`t_refund_order` 表名、4xxx/5xxx 错误码段。重启代付/退款时按 `sql/CONVENTIONS.md` 的独立表模式（各表自带状态机与唯一键）落地，届时再引入 `payout/`、`refund/` 域目录。
- 回调域当前与订单域同居 `controller/`、`service/`、`persistence/`；规模增长后再按 `callback/` 独立成域，不提前建空目录。

### 3.2 pay-merchant-service（拆分时新建，预先给出）

```
pay-merchant-service/src/main/java/com/onepay/merchant/
├── MerchantApplication.java
├── merchant/                   商户领域：入驻、审核、启停
│   ├── controller/  service/  domain/  persistence/
├── appconfig/                  应用渠道配置领域：应用注册、渠道参数
│   ├── controller/  service/  domain/  persistence/
│   └── secret/                 密钥子域：加密存取、访问审计（对应 _secret 表）
└── config/
```

### 3.3 pay-common 目标内容清单

| 保留 | 说明 |
|---|---|
| `response/ApiResponse`、`PageResponse`、`request/PageRequest` | 跨服务 API 契约骨架，纯复用 |
| `exception/BusinessException`、`SystemException` | 异常骨架 |
| `exception/ErrorCode` | **改造**：由枚举改为接口（getCode/getMessage）+ `CommonErrorCode` 枚举仅含 1xxx |
| `exception/GlobalExceptionHandler` | 保留，作为通用兜底 advice；泛化 `ApiResponse.fail` 签名接受 ErrorCode 接口 |
| `util/IpUtils` | 保留 |

**明确不进 pay-common 的**：任何 3xxx/2xxx 业务错误码、任何领域枚举、任何 Mapper/Entity、任何渠道 SDK 封装。

### 3.4 docs/ 结构建议

```
docs/
├── STRUCTURE.md            本文档：结构定案与迁移记录
├── error-codes.md          全局错误码段分配登记表（服务→码段→负责人）
└── adr/                    轻量架构决策记录（可选）
    └── 001-no-root-aggregator.md   记录"不聚合"决策与理由，防止后人反复翻案
```

原则：约定类文档（MODEL.md）留驻各服务模块内（离代码最近），跨服务的治理类文档（错误码登记、决策记录）进 docs/。

（2026-10-22 更新：表结构已按方案 B 调整为 t_order 主表 + 类型扩展表，见 §5 执行记录；目录结构不受影响。）

---

## 4. 迁移路线（零风险 → 低风险 → 需要决策）

### 第一梯队：零风险（纯文档 / 删除空壳，可立即执行）

| # | 动作 | 影响面 | 可立即执行 |
|---|---|---|---|
| 1 | 重写根 `AGENTS.md` 反映真实结构（或指向 docs/STRUCTURE.md） | 无代码影响 | ✅ |
| 2 | MODEL.md：`model/` 表述改为 `service/domain/`（定案见 2.b，待确认后执行则移到低风险段） | 文档 | ✅（若接受 service/domain 定案） |
| 3 | 删除 `controller/admin/` 空目录 | 无（git 不追踪） | ✅ |
| 4 | 修 `application-dev.yml` 失效的 logging 包名（`infrastructure.persistence.mapper` → `persistence.mapper`） | 一行配置 | ✅ |
| 5 | 新增 `docs/error-codes.md` 码段登记 + application.yml profile 约定文字（进本目录或 CONVENTIONS） | 文档 | ✅ |
| 6 | MODEL.md 补记 "Gateway 防腐层" 约定（2.g 结论） | 文档 | ✅ |

### 第二梯队：低风险（小型代码改动，各步独立、可编译验证）

| # | 动作 | 影响面 | 可立即执行 |
|---|---|---|---|
| 7 | ErrorCode 拆分：接口化 + 3001-3004 迁 `com.onepay.order.common.enums`（或 `payment/`）为 `OrderErrorCode`；GlobalExceptionHandler 泛化签名 | pay-common + order-service 全部 ErrorCode 引用点（Model/ServiceImpl/Controller），编译器兜底 | ✅（一次改动，编译+46 测试通过即完成） |
| 8 | `PaymentOrderTest` 移包到 `service/domain/`（与 2.b 定案配套） | 一个测试文件 package 行 | ✅ |
| 9 | 加 springdoc-openapi + Controller/DTO 注解 | pom + controller 注解 | ✅ |
| 10 | 加 ArchUnit 三条守护规则（2.f） | test 依赖 + 新测试类 | ✅ |
| 11 | `scripts/build-all.sh`（common → order-service 顺序构建） | 新脚本，不动 POM | ✅ |
| 12 | GitHub Actions 最小 CI | 新文件 | ✅ |

### 第三梯队：需要决策（与既有决策冲突或方向性定案）**[待用户拍板]**

| # | 动作 | 冲突点 / 决策点 | 推荐 |
|---|---|---|---|
| 13 | 父 POM 引入 `${revision}` + flatten-maven-plugin，统一内部构件版本 | **改父 POM**（禁改约束）；聚合 POM 用户已明确不要，本项不涉及聚合 | 若允许改父 POM：强烈推荐；否则维持现状并把双处改版本登记为已知代价 |
| 14 | 是否引入 spotless/checkstyle 门禁 | 若走父 POM pluginManagement 则触"禁改父 POM"；否则各模块 pom 重复配置 | 推荐引入；配置放置方式跟 13 的结论走 |
| 15 | 包结构按领域重组（2.d 方案）：refund/payout/callback 开工时按 `payment/refund/payout/callback` 领域目录落地；payment 全套是否随迁 | 方向性定案；payment 迁移涉及全部 import 与测试路径，一次成型 vs 分领域渐进 | 推荐：refund 开工即用新结构；payment 是否随迁可绑定到 refund 动工时一次做（避免两次大 import 重构） |

### 与用户既有决策的冲突标注汇总
- **根聚合 POM**：用户已明确不要 → 本路线**不包含**此动作，仅提供利弊（2.a）与 ADR 留档建议（3.4）。
- **父 POM 禁改**：第 13、14 步（`${revision}`、插件托管）与之冲突 → 标注待拍板，未拍板前不得执行。
- **MODEL.md 的 `model/`**：与用户已移动的 `service/domain/` 现状冲突 → 推荐以现状定案（文档向代码低头），待确认。

---

## 附录

### A. 当前 102 个测试的分布评估

| 层 | 用例 | 占比 | 评估 |
|---|---|---|---|
| 领域模型 | 15 (`OrderTest`) | 15% | ✅ 健康。充血模型范式下领域测试本应是重头，符合金字塔"重单元"形态；MODEL.md 要求不 mock 不连库，做到了 |
| service 编排 | 31 (`OrderServiceTest` 23 + `ChannelCallbackServiceImplTest` 8) | 30% | ✅ 足够。mock Repository 验证编排、幂等重放与回调分发/失败口径 |
| 转换器（entity↔domain + DTO） | 12 | 12% | ✅ 合理。MapStruct 转换器测试多为"防退化"性质（@Mapping ignore 是否生效），单测便宜；不建议削减 |
| controller | 16 (`OrderControllerTest` 14 + `CallbackControllerTest` 2) | 16% | ✅ 覆盖创建/批量/单查/分页与回调的绑定、校验、商户隔离分支 |
| 鉴权 / DTO / 架构守护 | 19（`SignatureAuthFilterTest` 7 + `OrderCreateReqDTOTest` 5 + `OrderBatchCreateReqDTOTest` 3 + `ArchitectureTest` 4 `@ArchTest`） | 18% | ✅ 签名鉴权、DTO 级联校验与分层规则均有自动守护 |
| common | 9 (`PageResponseTest` 5 + `PageRequestTest` 4) | 9% | ✅ 公共件有测试已是加分项 |

**结论**：金字塔整体形态健康（单元厚、薄 Web、零手工集成）。两个短板：① 缺一条端到端集成测试（连库或 testcontainers 验证 repository Impl 的真实 SQL 与唯一键冲突/幂等回查路径——`OrderServiceImpl` 的创建编排是核心逻辑，目前只有 mock 版验证）；② repository Impl 层零覆盖（`OrderRepositoryImpl` 无测试）。建议：不强求立即补，作为 CI 落地后的第一批增强项（testcontainers 起步）。

### B. MODEL.md 与 CONVENTIONS.md 的合并建议

**结论：不合并，改为分工 + 互相引用。**

- 两文档粒度与受众不同：`pay-order-service/MODEL.md` 是**代码结构范式**（分层、充血模型、MapStruct 铁律、测试规范），受众是写 Java 的人，且自称"后续服务样板"——它属于服务模板，留在模块内离代码最近；`sql/CONVENTIONS.md` 是**数据层硬规则**（表命名、审计列、金额单位、拆库口径），受众横跨 SQL 与建表校验脚本，放 `sql/` 与 DDL 同居合理。
- 合并的实际害处：MODEL.md 若并入 sql/CONVENTIONS.md 会把"服务模板"绑死在 sql/ 目录（第二个服务落地时要回 sql/ 目录抄 Java 规范）；反之把建表规则塞进某服务模块则失去跨服务约束力。
- **互相引用的动作**（零风险，随第一梯队文档批次执行）：
  1. MODEL.md 头部加一行："数据表规范见 `sql/CONVENTIONS.md`；错误码段分配见 `docs/error-codes.md`"。
  2. sql/CONVENTIONS.md 尾部加一行："服务代码分层与领域模型范式见 `pay-order-service/MODEL.md`（后续服务照此模板）"。
  3. MODEL.md 中 `model/` → `service/domain/` 的勘误（2.b 定案后）完成后，MODEL.md 即为唯一权威的代码范式文档。

## 5. 执行记录

> 历史记录口径：以下条目保留记录当时用词（PaymentOrder / 代收 / payment 等）作为演进轨迹，不回改；当前命名权威为 live 代码 + 执行记录 #27（订单 / Order / t_order）。

> 日期：2026-10-21。以下为第二梯队剩余步骤（7/8/9/10/13/14）与第三梯队定案的落地登记。

| 步骤 | 内容 | 状态 |
|---|---|---|
| 7. ErrorCode 接口化拆分 | `pay-common` 新增 `ErrorCode` 接口 + `CommonErrorCode`（1001/1002）；3xxx 订单码迁 `pay-order-service` `com.onepay.order.common.enums.OrderErrorCode`；BusinessException/SystemException/ApiResponse/GlobalExceptionHandler 全部走接口类型 | ✅ |
| 8. PaymentOrderTest 移包 | `com.onepay.order.model` → `com.onepay.order.service.domain`，`model/` 目录删除，内容不变 | ✅ |
| 9. springdoc 接入 | `springdoc-openapi-starter-webmvc-ui` 2.5.0（父 POM 未托管，显式版本）；Controller `@Tag` + 3×`@Operation`；`OrderCreateReqDTO` 全字段 `@Schema`、`PaymentOrderRespDTO` 类级 `@Schema`；`application.yml` 增加 `springdoc.api-docs.path=/v3/api-docs` 与 `springdoc.swagger-ui.path=/swagger-ui.html` | ✅ |
| 10. ArchUnit 守护规则 | `archunit-junit5` 1.3.0（test scope，显式版本）；`ArchitectureTest` 三条规则：① `service.domain..` 不依赖 controller/persistence/impl；② `service.impl..` 不依赖 `persistence.mapper..`；③ `controller..` 不依赖 persistence 与 impl（`controller.api.converter..` 豁免——现状承接 entity→DTO 转换） | ✅ |
| 13. revision + flatten | `pay-parent` 引入 `<revision>1.0.0-SNAPSHOT</revision>`，project version 用 `${revision}`；`flatten-maven-plugin` 1.6.0（resolveCiFriendliesOnly，updatePomFile=true，process-resources flatten / clean flatten.clean），在父 POM `<plugins>` 激活供子模块继承；两个子模块 parent/project/内部依赖版本全部 `${revision}` | ✅ |
| 14. spotless 门禁 | `spotless-maven-plugin` 2.44.0（父 POM 未托管，不进 pluginManagement）；配置仅 `removeUnusedImports()` + `importOrder()`（字母序），不配 pom、不用 ratchetFrom；已执行 `spotless:apply`（diff 仅 import 区块）；CI 的 pay-common/pay-order-service 步骤前各加 `mvn spotless:check` | ✅ |
| 15. 本节文档 | 即本节 | ✅ |
| 16. 订单主从表重构（2026-10-22 定案，方案 B） | `sql/pay_order.sql` 重写为主从口径：公共主表 `t_order`（公共状态 + uk_merchant_type_out_trade）+ 三张类型扩展表（t_payment/t_payout/t_refund_order_detail，uk_order_id），三张旧独立订单表 DDL 删除；实体 `OrderEntity` + 两张 Detail 实体（退款表 Entity/Mapper 留待退款批次），旧三实体与三 Mapper 删除；`OrderStatus`/`PayoutStatus` 增 `toCommonCode()` 公共状态映射，`OrderType` 增 REFUND(3)；Repository 改主从双写 `save(master, detail)` + `pageMaster`/`findDetailsByOrderIds`（防 N+1）；Converter 改 master+detail 双源；service 语义不变（payment 无重试、payout 3 次换号重试经 updateMaster） | ✅ |
| 17. 统一端点 + 策略路由 + 退款全链路（2026-10-22 定案） | `POST /api/v1/orders` 即统一入口（POST /unified 删除，GET /unified/{orderNo} 与 GET /unified 查询保留，POST /batch 保留仅代收口径）；策略模式显式化：`service/strategy/OrderCreateStrategy` + Payment/Payout/Refund 三实现（@Component，Spring 收集注入 OrderUnifiedServiceImpl 按 orderType 路由）；OrderUnifiedCreateReqDTO/RespDTO 增 refund 组件（三选一互斥校验对称扩展）；退款全链路：`RefundStatus`（0-处理中 1-成功 2-失败，toCommonCode）、`RefundErrorCode`（5xxx）、`RefundOrder` 充血聚合根（R 前缀单号、额度校验含处理中占用）、`RefundOrderDetailEntity`+Mapper、`RefundOrderRepository`（saveMasterAndDetail/sumActiveRefundAmount）、`RefundOrderDtoConverter`、`RefundOrderService(+impl)`（跨域只读 PaymentOrderRepository）、查询端点 GET /api/v1/orders/refund-orders/{refundNo}；额度并发为"查询-校验-写入"（已知限制见 MODEL.md） | ✅ |
| 18. 统一创建入参多态化（2026-10-22 二次定案） | `OrderUnifiedCreateReqDTO`（orderType + 三子对象组合）整个删除；统一创建入参改为直接接收抽象基类 `OrderCreateReqDTO`——orderType 字段下沉基类（@NotNull），基类标 `@JsonTypeInfo(Id.NAME, property="orderType", EXISTING_PROPERTY, visible=true)` + `@JsonSubTypes` 显式注册三子类（name="1"/"2"/"3"），JSON 扁平化；三选一互斥校验随包裹层删除（类型与码一致性由多态反序列化保证）；`OrderCreateStrategy.create` 入参改 `OrderCreateReqDTO`（三实现向下强转 + Javadoc 说明双重保证）；`OrderService.create` 同步改签名；controller `@Valid @RequestBody OrderCreateReqDTO`；测试适配（controller 扁平 JSON 三类型 + 非法/缺失 orderType 用例，service 互斥用例改多态一致性断言，批量/直连代付用例补 orderType），148 用例全绿；详见 pay-order-service/MODEL.md 统一入口口径节 | ✅ |

| 19. 退款账务闭环 + 并发 + 额度口径（2026-10-23，评审 DB-02/03/06） | `RefundOrderService` 新增 `markRefundSuccess(refundNo, channelRefundNo, refundedAt)` / `markRefundFailed(refundNo, errCode, errMsg)`（@Transactional，供 W5 回调/人工补偿）：锁定退款单主表行 → 重建 RefundOrder 并迁移状态 → 成功时锁定原代收单行、`Order.applyRefund` 累计并在同一事务回写原单主表公共状态（`toCommonCode`=2）与扩展表 refund_amount/域状态，退款单主表状态=2、扩展表 channel_refund_no/refunded_at；幂等：已目标终态跳过、相反终态抛 5005（RefundOrder 断言兜底）。并发（DB-03）：createRefund 改为先 `OrderRepository#lockMasterById`（`OrderMapper#lockById`，FOR UPDATE）再聚合-校验-写入，行锁串行化同原单退款创建。额度（DB-06）：`sumActiveRefundAmount` 仅统计处理中（公共状态 1），成功退款已累计于原单 refund_amount，防双算。新增 `OrderMapper#lockByOrderNo`、`RefundOrderRepository#lockMasterByOrderNo/updateMasterAndDetail`、`OrderRepository#updateDetail`；修复 `Order.applyRefund` 全额判定 Long 引用比较缺陷（超出缓存区间恒不为全额）。测试 RefundOrderServiceTest 10→18（回写/幂等/5005/锁顺序/口径），总 145→153 全绿。 | ✅ |

| 20. 鉴权签名 + 商户隔离 + 跨商户退款校验（2026-10-23，评审 API-01/02） | 新增 `config/security/`：`MerchantContext`（ThreadLocal + require/clear）、`MerchantCredentialProperties`（`pay.security`）、`SignatureAuthFilter`（OncePerRequestFilter，X-Merchant-Id/X-Timestamp/X-Nonce/X-Signature，HMAC-SHA256 小写 hex，签名串 `merchantId\nMETHOD\nrequestURI\ntimestamp\nnonce\nbody`，5 分钟时间窗，进程内 nonce 防重放，白名单仅 v3/api-docs、swagger-ui、actuator；filter 内直接写 ApiResponse，未授权 1003）；`CommonErrorCode` 增 1003；OrderController 商户隔离：创建/批量 body merchantId、分页参数 merchantId（空则强制认证商户）、单查响应归属校验（越权 3001/4001/5001）；RefundOrderServiceImpl 锁定原单后校验原单商户 = 请求商户（不一致 5002）；`application.yml` 增加 pay.security 开发示例；修复 `@PathVariable String orderNo` 未显式命名（standalone 无 -parameters 时解析失败）。测试 +15（SignatureAuthFilterTest 7、OrderControllerTest +7、RefundOrderServiceTest +1），总 153→168 全绿。 | ✅ |
| 21. 状态推进入口 W5a（2026-10-23） | 新增 `CallbackProcessStatus`（0-待处理/1-成功/2-失败，含 PENDING_CODE/SUCCESS_CODE/FAILED_CODE 常量）、`ChannelCallbackRepository(+impl)`（findByCallbackNo/save/update）、`ChannelCallbackService(+impl)`（`ingest` 不加事务：callbackNo 空则生成 C 前缀，命中流水幂等返回；未命中先落待处理流水独立提交，再按 callbackType 分发支付/退款/代付 mark*，异常不抛出、置 2 + fail_count+1 + process_err_msg 截断 512）、`CallbackController`（POST /api/v1/callbacks，仍需商户签名）；代收 `OrderService` 新增 `markPaid/markPayFailed`（行锁 + 幂等，3002 兜底；仓储新增 `lockMasterByOrderNo`）；代付 `PayoutOrderService` 新增 `approve/reject/markPaying/markPaid/markPayFailed/close`（行锁 + 幂等，4002 兜底；仓储新增 `lockMasterByOrderNo`/`updateDetail`）；`PayoutOpsController`（/api/v1/payouts-ops/{payoutNo}/approve|reject|pay|close，归属校验越权 4001，当前为商户自助 + 运维共用简化口径）；`PayoutAuditReqDTO`。测试新增 30 例（回调 service 8、代收 service +3、代付 service +10、CallbackController 2、PayoutOpsController 7），全量 196 全绿。 | ✅ |
| 22. 创建幂等重放 W5b（2026-10-23，评审 API-03） | 三个仓储新增 `findByMerchantTypeAndOutTradeNo(merchantId, orderType, outTradeNo)`（LambdaQueryWrapper 三条件 eq，返回整行）；三个域 service 的 `create`/`createRefund` 增加载荷一致性判定与重放：同键同载荷返回首次创建订单（已存在平台单号 + 存储域状态，手工 builder 响应，不新建），同键异载荷维持 3003/4005/5004（消息带 outTradeNo）；`save` 捕获 `DuplicateKeyException` 后按幂等键回查作并发兜底（同载荷返回原单、异载荷冲突；查不到代收 SystemException / 代付换号重试 / 退款 5004）。退款重放判定前置于原单锁定与额度校验（避免已成功退款重放被额度校验误判 5003），原单业务号按"不查原单、纯载荷比较"口径不参与判定。批量 `createBatch` 不做重放，重复单号仍整批 3003。测试新增 10 例（代收 4、代付 3、退款 3），全量 206 全绿。 | ✅ |

| 23. 订单分表定案（2026-10-23，用户拍板：推翻主从表、改三表） | `sql/pay_order.sql` 重写为三张独立订单表 `t_order` / `t_payout_order` / `t_refund_order`（`t_channel_callback` 原样保留）：删 `t_order` 与三张 `*_detail` 扩展表；每表自带 `order_no`、`status`（本域状态机，代收 0-6 / 代付 0-5 / 退款 0-2）、`uk_order_no`、`uk_merchant_out_trade(merchant_id, out_trade_no)` 与单表查询索引；退款表同时落 `original_order_no` + `original_order_id` 关联原代收单。代码侧：删 `OrderEntity`/三张 `*DetailEntity`/`OrderMapper`/三张 `*DetailMapper`，新增三个单表实体 + Mapper（各含 `lockByOrderNo` FOR UPDATE）；Repository 全部改单表 `save/update/findByOrderNo/findByMerchantAndOutTradeNo/lockByOrderNo/existsByMerchantAndOutTradeNo/page(page,size,merchantId,status)`，退款额外 `sumProcessingAmount(originalOrderNo)`；Converter 改三层单源（entity：toEntity/updateEntity/fromEntity；DTO：toQueryDTO/toQuerySimpleDTO）；service 去掉 orderType 参数与 join 分页，创建保存语义不变（代收撞 uk 不重试、代付 3 次换号重试、退款撞 uk 转 5004、幂等重放保留）。`sql/CONVENTIONS.md` 主从表小节替换为"订单分表模式（2026-10-23 定案）"，单号列约定改为平台 50 / 商户与渠道 64。测试全量适配（218 例全绿）。 | ✅ |
| 24. DTO 类型扁平化（2026-10-23） | 删除抽象基类 `dto/OrderCreateReqDTO`，merchantId/outTradeNo/amount/notifyUrl（含 JSR-380 注解与 @Schema）下沉到 OrderCreateReqDTO / PayoutCreateReqDTO / RefundCreateReqDTO，三者改为 `@Builder @Data @NoArgsConstructor @AllArgsConstructor`（删除 @SuperBuilder 与 @EqualsAndHashCode(callSuper=true)）；`OrderBatchCreateReqDTO` 元素类型不变；全模块引用（Javadoc/import）清理完毕，DTO 测试补公共字段 JSR-380 校验断言 | ✅ |

| 25. 删除代付/退款（2026-10-23） | 按用户要求整域删除 pay-order-service 的代付（Payout）与退款（Refund）功能，保留纯代收可编译、测试全绿的基线。**删除范围**：controller（PayoutOrderController/PayoutOpsController/RefundOrderController）、service+impl（PayoutOrderService/RefundOrderService 及实现）、domain（PayoutOrder/RefundOrder）、enums（PayoutStatus/RefundStatus/PayoutErrorCode/RefundErrorCode）、persistence（Entity/Mapper/Repository 及实现）、converter（4 个）、dto（5 个）共 30 个主代码文件，及 13 个对应测试文件；`Order.applyRefund` 一并删除（已无调用者）。**适配**：`OrderService` 单查仅 P 前缀路由（T/R → 1001“代付/退款查询暂未提供”，未知前缀 1001 含 P/T/R 提示）、分页仅 ORDER（2/3 → 1001“代付/退款分页暂未提供”）；`OrderQueryController` 归属校验仅保留 ORDER 分支；`ChannelCallbackServiceImpl` 仅处理支付回调（type 2/3 → 记录处理失败，流水保留）；ArchUnit 删除 Payout 域互斥规则。**保留决策**：`OrderType` 枚举值 PAYOUT(2)/REFUND(3) 预留；`OrderStatus.REFUNDED/PART_REFUNDED` 与 `Order.refundAmount`/`t_order.refund_amount` 作为代收表结构兼容保留；4xxx/5xxx 错误码段保留登记（状态改预留）；`ChannelCallbackReqDTO.callbackType` 校验范围仍为 1-3。**文档**：`sql/pay_order.sql` 删除 t_payout_order/t_refund_order、`sql/CONVENTIONS.md` 分表小节改单表口径、`MODEL.md` 删除代付/退款口径、`docs/error-codes.md` 4xxx/5xxx 改预留。 |

| 26. 合并查询控制器与服务到代收域（2026-10-23） | 删除 `OrderQueryController`、原统一查询 `OrderService`、`OrderServiceImpl`、`OrderUnifiedQueryRespDTO`，单查/分页并入 `OrderController`（`GET /api/v1/orders/{orderNo}`、`GET /api/v1/orders`）与 `OrderService`：单查直接查代收表（无前缀路由、无 T/R“暂未提供”分支，查不到 3001，越权同样 3001）；分页无 orderType 参数，merchantId 为空取认证商户、非空不等 1003。测试：原 OrderQueryControllerTest 有效用例迁入 OrderControllerTest，删除 OrderServiceImplTest；`MODEL.md` 端点矩阵收敛为代收四端点并改写接口拆分小节。 | ✅ |

| 27. 订单术语统一（2026-10-25） | Live 产物统一为 `订单 / Order / t_order`：Java main+test 的 Javadoc/注释/OpenAPI（`@Tag("订单")`；`@Operation` 创建订单 / 批量创建订单 / 按平台单号查询订单 / 分页查询订单；DTO `@Schema` 描述）、`OrderType.ORDER(1, "订单")`、`sql/pay_order.sql` 注释与表/列 COMMENT、`sql/CONVENTIONS.md`、`MODEL.md`、本文件 §1 现状与 §3.1 目标结构全部改用订单口径；live 标识符/表/URL/库名不再出现 Payment/Collection 词根，`代收` 标签从 live 产物移除。包名、模块名、库名 `pay_order`、类名、URL、错误码、状态枚举均未变；§5 历史记录按原词保留作为演进轨迹。 | ✅ |

### 第三梯队定案结论

- **revision 已引入**：全仓版本统一由 `pay-parent` 的 `<revision>` 管理，install/deploy 的 POM 经 flatten 还原为字面版本，`.flattened-pom.xml` 已入 `.gitignore`。
- **spotless 已引入**：两业务模块各挂 2.44.0 插件（最小配置：无用 import 清理 + import 字母序），CI 增加两道 `spotless:check` 门禁；后续新代码 import 不规范将在 CI 拦截。
- **领域重组**：定为 refund 开工时按 `payment-refund-payout-callback` 目录结构落地，payment 随迁一次成型，不再单独排期。

- **2026-10-21 converter 重构**：两个 MapStruct 转换器统一收敛到顶层 `pay-order-service/src/main/java/com/onepay/order/converter/`（`controller/api/converter/`、`persistence/converter/` 删除）；DTO→domain 组装归位为 `OrderCreateReqDTO#toDomain(String)`（委托 `PaymentOrder.create`）；service 入参领域化（`create(PaymentOrder order)`，出参仍 RespDTO 视图）；ArchUnit 移除 `controller.api.converter..` 豁免并新增第 4 条规则（service.impl 不得依赖 controller 层除 `controller.api.dto` 外的类）。

- **2026-10-22 用户手动 DDD 重组回退至 MVC+充血模型定稿结构**：删除 `application/`（AppService/impl/command 空壳）、`domain/`（model/repository/service 空壳 DomainService+Impl）、`adapter/`、`infrastructure/` 四层目录；归位映射——`adapter/controller/PaymentOrderController` → `controller/api/`（恢复 clientIp 兜底 `IpUtils.getClientIp` + `orderService.create(request, clientIp)`）、`OrderCreateRequest/OrderCreateResponse` → `controller/api/dto/OrderCreateReqDTO/PaymentOrderRespDTO`（DTO 保留 `toDomain(String)`）、`application/PaymentOrderAppService+impl` → `service/PaymentOrderService+impl`（签名恢复 `create(OrderCreateReqDTO, String clientIp)`，修复 create 内 `request/clientIp` 未定义变量的编译断链）、`domain/model/PaymentOrder` → `service/domain/`、`domain/repository/PaymentOrderRepository` → `persistence/repository/`、`infrastructure/dao/{entity,mapper}` → `persistence/{entity,mapper}`、`infrastructure/common/enums` → `common/enums`、`infrastructure/config` → `config/`、`application/service/OrderNoGenerator` → `service/`；`OrderApplication` @MapperScan 修正为 `com.onepay.order.persistence.mapper`；测试同步移包改名（`PaymentOrderAppServiceTest` → `PaymentOrderServiceTest`、`OrderCreateRequestTest` → `OrderCreateReqDTOTest`），ArchUnit 保持 4 条 MVC 规则不变。验证：`mvn package`/`mvn test` 全绿，47 用例（21+8+4+4+3+7）通过。

- **父 POM 禁改约束已由用户解除**（2026-10-21）：原"pay-parent/pom.xml 不允许修改"的限制取消，步骤 13/14 据此对父 POM 做了 revision/flatten 修改；父 POM 职责保持最小——只管第三方依赖版本与全局编译配置。
- 验证基线：pay-common 5 用例 + pay-order-service 49 用例（46 业务 + 3 ArchUnit）全绿；`scripts/build-all.sh` 全仓构建通过。
- **2026-10-22 用户手动扁平化 controller 层**：`controller/api/` 并入 `controller/`，DTO 移至顶层 `dto/`（OrderCreateReqDTO/PaymentOrderRespDTO），测试包同步；ArchUnit 第 4 条白名单同步为 `..dto..`。
- **2026-10-22 对象分类学整理**：MODEL.md 新增 DTO/DO/Entity/VO 分类表（VO 不引入双轨；服务间契约对象预留），PaymentOrderRespDTO 补全字段注释。
- **2026-10-22 service 入参 DTO 定案（方案 A）**：service 入参收顶层 dto/ DTO、出参 RespDTO；ArchUnit dto 白名为该定案守护；Cmd/服务间契约对象模式暂缓，需要时再启。
- **2026-10-22 删除 client_ip 字段**：t_payment_order 与 PaymentOrderEntity/PaymentOrder/OrderCreateReqDTO/PaymentOrderRespDTO/converter/service/controller 全链路移除 clientIp；create(OrderCreateReqDTO) 单参签名；IpUtils 类保留 pay-common 未删。
- **2026-10-22 批量创建订单接口**：`POST /api/v1/orders/batch`（`PaymentOrderController#createBatch`）；新增 `dto/OrderBatchCreateReqDTO`（`@NotEmpty`/`@Size(max=100)`/`@Valid` 级联 + `toDomains()`）与 `dto/OrderBatchCreateRespDTO`（orders + successCount）；`PaymentOrderService#createBatch` 原子语义（单事务逐单查重+落库，任一失败整批抛 3003/3004；撞键复用 saveWithRetry）；响应组装统一为 `dtoConverter.toDTO(entity)` 完整视图（单接口同步修正——原手工 builder 只填三字段致既有 status/orderNo 断言失败）。测试 +11（service 5、controller 3、DTO 3），62 用例全绿。
- **2026-10-22 查询出参分离**：新增 `dto/OrderQueryRespDTO`（与 OrderCreateRespDTO 同 20 字段，@Schema description "支付订单查询响应"）；converter 删除旧 toDTO/toSimpleDTO（OrderCreateRespDTO 版），新增 `toQueryDTO`/`toQuerySimpleDTO`（同 statusDesc 限定与 12 个 ignore 清单）；`PaymentOrderService#findByOrderNo/page` 与 controller 两查询端点改用 OrderQueryRespDTO，create/createBatch 仍走 OrderCreateRespDTO（手工 builder 组装不变）。测试同步（converter 4 例、service page、controller sampleResponse），62 用例全绿。
- **2026-10-22 接口拆分定案（方案 C）**：代收/代付/退款三类型接口分开——/api/v1/orders（代收，PaymentOrderService）、/api/v1/payouts（代付，PayoutOrderService，新建）、/api/v1/refunds（退款，单独实现，待开工）；依据：三张表（t_payment_order/t_payout_order/t_refund_order）与三个状态机已在 DDL 层拆分，接口层拆分显式化既有边界；DTO/状态机/校验互不污染；与领域目录演进（payment/payout/refund）同构。
- **2026-10-22 代付命名定案**：Payout（业界标准：Stripe/Adyen/微信支付文档用语），词根三件套 payment/payout/refund；URL /api/v1/payouts。
- **2026-10-22 代付链路落地（方案 C）**：新增 `PayoutStatus`/`PayoutErrorCode`（4xxx）、`service/domain/PayoutOrder`（充血聚合根，行为方法 approve/reject/markPaying/markPaid/markPayFailed/close/markRiskHit）、`PayoutOrderRepository(+impl)`、`converter/PayoutOrderDtoConverter`、`dto/PayoutCreateReqDTO`/`PayoutCreateRespDTO`/`PayoutQueryRespDTO`、`service/PayoutOrderService(+impl)`、`controller/PayoutController`（POST / GET {payoutNo} / GET 分页，/api/v1/payouts）；`OrderNoGenerator` 扩展 `generate(prefix)` 支持 T 前缀（P 调用兼容）；测试 +18（domain 16、service 6、controller 6、converter 5 含 ArchUnit 计数口径），docs/error-codes.md 登记 4xxx、MODEL.md 补对象分类学与代付口径。
- **2026-10-22 统一入口定案（合并代收/代付，推翻同日方案 C 的三接口分开）**：新增 `common/enums/OrderType`（1-代收 PAYMENT、2-代付 PAYOUT，TINYINT 语义）、`dto/OrderUnifiedCreateReqDTO`（orderType + payment/payout 组合透传，子 DTO 的 JSR-380 注解原样生效；互斥校验在 service 层抛 1001）、`dto/OrderUnifiedCreateRespDTO`/`dto/OrderUnifiedQueryRespDTO`（orderType + 非活动侧 null 包装）、`service/OrderUnifiedService(+impl)`（组合 PaymentOrderService/PayoutOrderService 接口分流，不注入 repository；单号前缀 P/T 路由查询）；PaymentOrderController 新增 `POST /unified`、`GET /unified/{orderNo}`（@PathVariable 显式 name——Spring 6.1 移除 LocalVariableTableParameterNameDiscoverer 后裸 @PathVariable 在无 -parameters 编译下解析失败）、`GET /unified` 三端点；PayoutController 直连端点保留（双入口并存，unified 为推荐聚合入口）；批量创建暂不合并；ArchUnit 第 5 条域归属判定收紧为 `haveSimpleNameStartingWith("PaymentOrder"/"PayoutOrder")`，组合层 OrderUnifiedServiceImpl 合法注入两个域 service；测试 +14（service 11、controller 6 中的 unified 部分），docs/error-codes.md 无需动。
- **2026-10-22 DTO 由 record 迁移为 @Data class**：dto/ 下 11 个 record 全量改为等价 class（@Data；原带 @Builder 者补 @NoArgsConstructor/@AllArgsConstructor 四件套，OrderUnifiedCreateReqDTO 无 @Builder 仅 @Data+两构造器），字段顺序/注释/JSR-380/@Schema/@JsonFormat 注解原样下移；toDomain() 内改为直接字段访问；调用方 record 风格 accessor（orderNo()/orders()/payment() 等）全量改为 getXxx()；MODEL.md 对象分类学与 MapStruct 表述同步改 class 口径。

- **2026-10-22 表结构定案（方案 B：主表+扩展表，采纳外部评审建议）**：t_order 公共主表（含 order_type 与公共状态、幂等组合键 uk_merchant_type_out_trade）+ t_payment_order_detail/t_payout_order_detail/t_refund_order_detail 三张类型扩展表（order_id 1:1，专属字段下沉）；替代原 t_payment_order/t_payout_order/t_refund_order 三张独立宽表；退款经扩展表 original_order_id 关联原代收订单主键。代码侧重构由并行工作流执行。

- **2026-10-22 代收词根统一 Payment→Order**（用户手改启动，本次收尾）：`dto/OrderCreateReqDTO`/`OrderQueryRespDTO`、`service/OrderService(+impl)`、`service/strategy/OrderCreateStrategy` 用户已建；本次同步改名——`service/domain/PaymentOrder`→`Order`、`persistence/` 侧 `PaymentOrderDetailEntity`/`PaymentOrderDetailMapper`/`PaymentOrderRepository(+impl)`→`Order*`、`converter/PaymentOrderEntityConverter`/`PaymentOrderDtoConverter`→`Order*Converter`、`controller/PaymentOrderController`→`OrderController`（统一+订单资源入口，不含域词根；@Tag 改"订单"）、`dto/PaymentQueryRespDTO`→`PayoutQueryRespDTO`（代付查询 DTO 归位代付词根）、`OrderNoGenerator.PREFIX_PAYMENT`→`PREFIX_ORDER`（单号 P 前缀值不变）；测试类同步（`OrderControllerTest`/`OrderDtoConverterTest`/`OrderEntityConverterTest`/`OrderTest`）；ArchUnit 第 5 条域判定改 `haveSimpleNameStartingWith("Order")`（PayoutOrder 对称面不变）；DDL `t_payment_order_detail`→`t_order_detail`（sql/pay_order.sql，列不变，entity @TableName 同步）；`OrderUnifiedCreateRespDTO.payment` 字段名保留（orderType 语义统一契约字段，不改）。
- **2026-10-22 DTO 继承定案**（用户拍板，替代 MODEL.md"组合而非继承"旧口径）：三个子 DTO（OrderCreateReqDTO/PayoutCreateReqDTO/RefundCreateReqDTO）公共字段（merchantId/outTradeNo/amount/notifyUrl）上提至新增抽象基类 `dto/OrderCreateReqDTO`（@SuperBuilder @Data，无 toDomain、不实例化），子类 @SuperBuilder + @EqualsAndHashCode(callSuper=true) 继承复用；builder 链 API 兼容、JSR-380 对继承字段照常校验（unified @Valid 级联语义不变）、Jackson setter 反序列化正常。统一三合一入参定名 `OrderUnifiedCreateReqDTO`（orderType + order/payout/refund 组合透传），OrderService/四策略/controller/测试全链路同步；测试中 13 处子 DTO 全参构造改 builder（子类全参构造不再含继承字段），断言语义不变。

- **2026-10-23 接口拆分定案（用户拍板：创建按类型拆分 + 查询统一）**：删除原统一入口 controller，新建代收域 `OrderController`（POST /api/v1/orders 与 /batch）、`PayoutOrderController`（POST /api/v1/payout-orders）、`RefundOrderController`（POST /api/v1/refund-orders）、`OrderQueryController`（GET /api/v1/orders/{orderNo} 前缀路由 P/T/R；GET /api/v1/orders 分页 orderType 必填 1/2/3）；`OrderCreateReqDTO` 删除 orderType 与 `@JsonTypeInfo`/`@JsonSubTypes`（仅公共字段基类，子 DTO 请求体不再需要 orderType）；`service/strategy/` 整包与 `OrderService.create` 删除，`OrderServiceImpl` 仅保留查询（R 前缀纳入、分页 3 类路由）；`OrderUnifiedQueryRespDTO` 增加 refund 视图；`RefundOrderService.page`（退款域状态 0-2）与 `RefundOrderDtoConverter.toQuerySimpleDTO` 落地；运维/回调端点不变。测试：新增 4 个 controller 测试（26 例）、重写 OrderServiceImplTest（8 例）并补退款分页/精简映射用例，模块 219 例全绿、spotless:check 通过。详见 pay-order-service/MODEL.md 接口拆分定案节。
