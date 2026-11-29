# 支付订单服务：MVC + 充血模型约定（后续服务样板）

> 数据表规范见 ../sql/CONVENTIONS.md；错误码段分配见 ../../docs/error-codes.md；结构定案见 ../../docs/STRUCTURE.md

## 分层
- `controller/`：HTTP 入口，只做参数绑定与响应组装。
- 当前仅订单域（OrderController/Order*）。代付（Payout*）与退款（Refund*）功能已于 2026-10-23 整体删除，后续重新设计时按原域边界并行同构落地，域 service 互不引用。
- `dto/`：请求/响应 DTO（可变 class，@Data），与 controller 平级；请求 DTO 提供 toDomain() 组装方法（委托领域静态工厂）。
- `service/` + `service/impl/`：编排（事务、查重、落库重试、对象转换），**不承载业务规则**。
- `service/domain/`：充血领域实体（聚合根），纯 Java。
- `persistence/entity/` + `persistence/mapper/`：MyBatis-Plus 表映射，仅 getter/setter，无业务逻辑。
- `persistence/repository/`：仓储接口 + `*RepositoryImpl`（`@Repository`，注入 Mapper）。service 只依赖仓储接口，LambdaQueryWrapper / 分页构造等 Mapper 细节全部封装在 Impl；领域实体不接触 repository。
- `common/enums/`：业务枚举，带语义方法（如 `canPay()`/`isFinal()`）。
- 跨服务依赖走 `gateway/` 防腐层接口（如 `MerchantGateway`），禁止直连其他服务数据库；实现类必须收敛在 `gateway/` 内。

## 对象分类学

| 对象 | 命名 | 位置 | 职责 | 边界 |
|---|---|---|---|---|
| 请求 DTO | XxxCreateReqDTO / XxxBatchCreateReqDTO / XxxQueryReqDTO | dto/ | HTTP 入参契约：字段校验（JSR-380）、Swagger 文档、toDomain() 组装 | 不出 controller+service 边界；不含领域行为 |
| 统一请求 DTO | —（已删除，2026-10-23 接口拆分定案） | — | 原 `OrderUnifiedCreateReqDTO` 与多态基类统一入参均已退场：创建端点按类型拆分，请求体为具体子 DTO；三个创建 DTO 各自独立持有公共字段（无继承、无 @SuperBuilder，无 orderType、无 Jackson 多态注解） | 类型由端点签名确定，请求体不含 orderType |
| 响应 DTO | XxxCreateRespDTO（创建出参）/ XxxQueryRespDTO（查询出参） | dto/ | HTTP 出参视图；service 出参复用它（不另造 VO） | 可变 class（@Data）；字段为展示口径（含 statusDesc 派生字段） |
| 统一响应 DTO | OrderCreateRespDTO（统一创建响应，扁平类） | dto/ | 订单创建出参统一为扁平字段（orderType + orderNo/amount/status 等，无子对象）；查询出参直接使用域视图 `OrderQueryRespDTO`（单查 `ApiResponse<OrderQueryRespDTO>`、分页 `PageResponse<OrderQueryRespDTO>`），不再有统一查询包装层 | 扁平创建响应只做版本兼容，查询视图组装归订单域 service |
| 领域模型 | 无后缀（Order；PayoutOrder/RefundOrder 预留） | service/domain/ | 业务规则与状态迁移（充血模型） | 禁止泄漏到 controller/gateway；不出 service 包（除 dto 组装引用工厂） |
| 持久化实体 | `OrderEntity`（PayoutOrderEntity/RefundOrderEntity 预留） | persistence/entity/ | 表映射（MyBatis-Plus），纯 getter/setter；当前仅 t_order 单表承载订单全部字段与域状态 | 不出 persistence+service |
| VO | 不引入——响应 DTO 即视图对象，避免双轨 | — | — | — |
| 服务间契约 | （预留，当前无） | 预留 rpc/ 或独立模块 | 其它服务调用的入参/出参 | 与前端 DTO 分开定义，演进节奏独立；落地时另行定案 |

### 分表定案（2026-10-23；2026-10-23 二次收口：仅保留订单域）
- **单表（当前）**：仅 `t_order` 承载订单全部字段（公共字段与专属字段同表），持久化实体 `OrderEntity` + `OrderMapper`（提供 `lockByOrderNo`，SELECT ... FOR UPDATE）。代付/退款表已随功能删除，后续重新设计时按同规范新增。
- **单状态**：`status` 即订单域状态机（0-6），无跨类型公共状态、无 `toCommonCode()` 映射；领域枚举 code 与列值一一对应。5/6 退款态与 `refund_amount` 列保留作为表结构兼容。
- **单表读写**：repository 暴露 `save(entity)` / `update(entity)` / `findByOrderNo` / `findByMerchantAndOutTradeNo` / `lockByOrderNo` / `existsByMerchantAndOutTradeNo` / `page(page,size,merchantId,status)`；分页为单表过滤（merchantId/status 可空，status 原样精确匹配，created_at 倒序）。
- **幂等键**：`uk_order_no(order_no)` 与 `uk_merchant_out_trade(merchant_id, out_trade_no)`；查重/回查均在该表内按 (merchantId, outTradeNo) 进行。
- **创建幂等重放（W5b，API-03，单笔创建）**：同一 (merchantId, outTradeNo) 重复创建时按**载荷一致性**分流——关键字段一致 → 返回首次创建的订单（200，平台单号/域状态取已存在记录，不新建、不报冲突）；不一致 → 维持业务冲突码 3003。关键字段：amount/currency(空→CNY)/notifyUrl(空→"")/payChannel/payType/subject。**并发兜底**：`save` 捕获 `DuplicateKeyException` 后按幂等键回查，同载荷返回原单、异载荷抛冲突；查不到时维持 SystemException。**批量不重放**：`createBatch` 重复单号仍整批 3003 失败（预检即整批拒绝）。
- **单号**：订单号（P 前缀）即 order_no；`OrderNoGenerator` 另保留 T/R 前缀常量作为未来代付/退款重启时的单号扩展，查询侧已不再做前缀路由。
- **查询组装单源**：`toQueryDTO` / `toQuerySimpleDTO` 均以单个实体为源，status/statusDesc 直接取自该实体。

### 接口拆分定案（2026-10-23：订单域单控制器「创建 + 查询」）
- **结论**：推翻"统一入口 + 多态反序列化 + 策略路由"。原统一入口 controller 删除，职责由订单域 controller 承接（现命名 `OrderController`）；`service/strategy/` 整包删除（`OrderCreateStrategy` 接口、三实现、`OrderCreateStrategyContext`），原统一入口 `OrderService.create` 删除。**2026-10-23 删除代付/退款后**，再于同日把查询控制器与服务合并进订单域（原查询控制器、统一查询服务及其响应 DTO 全部删除，单查/分页能力并入 `OrderController` 与 `OrderService`），全服务只剩订单域一个 controller（创建 + 查询四端点）。枚举 `OrderType`（1-订单 2-代付 3-退款）保留值（PAYOUT/REFUND 预留）。
- **端点矩阵**：

| 方法 | 路径 | 入参 | 出参 | 委托 |
|---|---|---|---|---|
| POST | `/api/v1/orders` | `OrderCreateReqDTO` | `ApiResponse<OrderCreateRespDTO>` | `OrderService.create` |
| POST | `/api/v1/orders/batch` | `OrderBatchCreateReqDTO` | `ApiResponse<OrderBatchCreateRespDTO>` | `OrderService.createBatch` |
| GET | `/api/v1/orders/{orderNo}` | 路径单号（纯订单口径，不做前缀路由；查不到 3001） | `ApiResponse<OrderQueryRespDTO>` | `OrderService.findByOrderNo` |
| GET | `/api/v1/orders` | `merchantId`/`status` 可空 + `page`/`size`（无 orderType） | `PageResponse<OrderQueryRespDTO>` | `OrderService.page` |

> 代付/退款创建端点（`/api/v1/payout-orders`、`/api/v1/refund-orders`）与代付运维端点（`/api/v1/payouts-ops/**`）已随功能整域删除，后续重新设计时再新增。

- **创建分离**：类型由端点签名（具体子 DTO）确定，请求体不再需要 orderType；响应仍为统一扁平 `OrderCreateRespDTO`。批量仅创建订单，元素同样不含 orderType。回调 `/api/v1/callbacks` 保留（当前仅处理支付回调）。
- **查询归域（2026-10-23 合并后）**：查询不再是"统一编排"，而是订单域自身能力——单查/分页直接委托 `OrderService.findByOrderNo/page`，出参为 `OrderQueryRespDTO`；分页按 `t_order` 单表过滤（merchantId/status 可空，created_at 倒序），**无 orderType 参数**。单号不做前缀路由，查不到即 3001；越权同样按 3001 返回（防单号探测）。原统一查询响应（订单类型 + 订单子视图包装）与 "T/R 暂未提供" 分支已随统一查询层一并删除。
- **创建 DTO 无继承**：创建 DTO 独立持有公共字段（merchantId/outTradeNo/amount/notifyUrl 与 JSR-380 注解），**无继承、无 @SuperBuilder，无 orderType 字段及 `@JsonTypeInfo`/`@JsonSubTypes`**；反序列化为普通 POJO 绑定。当前仅 `OrderCreateReqDTO`。
- **商户隔离（口径不变）**：创建/批量 body merchantId 必须等于认证商户（1003，批量逐元素）；分页 merchantId 为空取认证商户、非空不等 1003；单查校验订单归属（3001，防单号探测）。
- 批量创建仍为原子语义（单事务、任一失败整批回滚），批量不做幂等重放。
- ArchUnit 口径：保留 domain/impl/controller/dto 四条分层规则；原"订单域↔代付域互不依赖"第 5 条规则随代付/退款域删除（已无约束对象），后续域落地时重新补回。

### 退款/代付口径（2026-10-23 已移除）
- 代付（4xxx / `PayoutStatus` / `PayoutOrder*`）与退款（5xxx / `RefundStatus` / `RefundOrder*`）代码已整体删除；错误码段保留、预留，后续重新设计时另行定案。

### 鉴权与商户隔离（2026-10-23，W4）
- **实现形态**：不引入 Spring Security；`config/security/SignatureAuthFilter`（`OncePerRequestFilter`，`@ConditionalOnProperty(prefix="pay.security", name="enabled", matchIfMissing=true)`）+ `MerchantContext`（ThreadLocal 认证商户，`require()` 未认证抛 1003，请求结束 finally 清理）+ `MerchantCredentialProperties`（`pay.security.merchant-secrets` 开发期配置）。所有 `/api/**` 入站请求必须签名；白名单仅 `/v3/api-docs/**`、`/swagger-ui/**`、`/actuator/**`（文档/健康检查），业务接口不豁免。
- **请求头**：`X-Merchant-Id`、`X-Timestamp`（epoch 毫秒）、`X-Nonce`、`X-Signature`。签名串固定为 `merchantId + "\n" + HTTP_METHOD + "\n" + requestURI + "\n" + timestamp + "\n" + nonce + "\n" + body`，HMAC-SHA256(商户 secret) 小写 hex，服务端 `MessageDigest.isEqual` 常量时间比较。
- **校验规则**：头缺失/商户号非法/商户无密钥配置/时间戳偏差 > 5 分钟/nonce 重放/签名不符 → 1003。过滤器内直接写回 `ApiResponse`（HTTP 200，与全局异常口径一致，filter 异常不经过 `@RestControllerAdvice`）。body 用 `ContentCachingRequestWrapper` 先读后传，避免 `@RequestBody` 读不到。
- **nonce 防重放**：进程内 `ConcurrentHashMap<nonce, 过期时间>`（容量 10 万，超限清理过期）；签名校验通过后才占用 nonce。**生产替换点**：多实例部署改为 Redis `SETNX + TTL`；`merchant-secrets` 改为商户服务/配置中心加密下发（禁止明文上生产）。
- **商户隔离（controller 薄适配，不改域 service 签名）**：创建接口请求体 `merchantId`、批量每个元素的 `merchantId` 必须等于认证商户，否则 1003；分页查询 `merchantId` 参数为空时强制使用认证商户、非空且不一致 → 1003；单查按单号无法在查询层过滤，controller 校验返回视图 `merchantId` 归属，越权按"不存在"返回（3001），防单号探测。

### 状态推进入口（2026-10-23，W5a）
- **入口**：`POST /api/v1/callbacks`（`CallbackController` → `ChannelCallbackService.ingest`）。入参 `ChannelCallbackReqDTO` 为渠道适配层<b>归一化后</b>的回调事实（channel/callbackType/orderNo/channelOrderNo/success/errCode/errMsg/rawData），本服务不解析渠道协议；验签、解析、去重在适配层完成。
- **事务边界**：`ingest` <b>刻意不加 `@Transactional`</b>——回调流水先独立落库（待处理，MP 自动提交），业务推进（订单 mark* 方法）以独立事务执行。业务失败/回滚不影响流水留痕，回调记录始终可追溯。
- **失败口径**：业务处理捕获 `Throwable`，<b>不向调用方抛出</b>：流水 `process_status=2`、`fail_count+1`、`process_err_msg` 记录异常信息（截断 512），响应 `ChannelCallbackRespDTO.processStatus=2` + 说明；成功则 `process_status=1` + `process_time`。HTTP 恒 200，避免渠道无意义重试风暴，重试由平台按流水驱动。
- **幂等口径**：`callbackNo` 为幂等键（空则由服务端生成 C 前缀，`OrderNoGenerator.PREFIX_CALLBACK`）。重复投递命中已有流水即直接返回该流水当前状态，不重复 save、不重复分发；业务侧 mark* 方法另有行锁 + 终态幂等兜底（双重保险）。
- **类型分发（当前仅支付回调）**：callbackType 1-支付 → `OrderService.markPaid/markPayFailed`；2-退款 / 3-代付为预留类型，服务端抛 `IllegalArgumentException("回调类型暂未支持: "+type)`，被 `process` 捕获记为处理失败（流水保留）。DTO 校验范围仍为 1-3，为将来恢复预留。
- **状态迁移经行锁**：订单的 mark* 先 `SELECT ... FOR UPDATE` 锁定本表行（`OrderMapper#lockByOrderNo`，repository 以 `lockByOrderNo` 暴露），同一单的重复/并发回调在行锁内串行化；幂等规则为"已是目标终态直接返回，相反终态抛域状态异常（订单 3002）"。
- **回调接口鉴权**：`/api/v1/callbacks` 同属 `/api/**`，<b>不豁免商户签名</b>；适配层以平台内部商户凭证（HMAC 头）调用。
- **新增组件**：`CallbackProcessStatus`（0/1/2，含 PENDING_CODE/SUCCESS_CODE/FAILED_CODE 常量）、`ChannelCallbackRepository(+impl)`、`ChannelCallbackService(+impl)`、`CallbackController`；订单 service 提供状态推进方法；订单仓储提供 `lockByOrderNo` 与 `update(entity)`。


转换关系与发生位置：前端→ReqDTO（controller @RequestBody 绑定）；ReqDTO→领域（dto.toDomain 委托工厂，输入侧组装）；领域↔Entity（converter/ MapStruct）；Entity→RespDTO（converter/ MapStruct）；RespDTO→前端（controller 返回 ApiResponse 包装）。原则：转换只发生在边界（HTTP/RPC/持久化），层内不转；目标是领域模型的方向必须委托静态工厂。

## 领域实体规范（以 `service/domain/Order.java` 为模板）
1. 位置 `service/domain/`，可变 class，手写必要 getter，**禁止 setter、禁止 lombok @Data**。
2. 字段对应业务列；id 可保留用于回填；审计列/软删列归持久化实体。
3. **静态工厂 `create(...)` 承载全部创建校验与默认值**，构造器私有，禁止裸 new。
4. **行为方法承载状态迁移与断言**（如 `markPaid`/`markPayFailed`/`close`）：
   - 前置校验当前状态，非法迁移抛 `BusinessException`（错误码见 pay-common）。
   - 迁移只通过行为方法发生，外部不得直接改状态字段。
5. 提供语义查询方法（`isFinal()` 等），状态判断调用枚举方法而非裸比较。

## 同步机制
- 领域对象 ↔ 持久化实体 / 实体 ↔ 响应 DTO：统一走 MapStruct 转换器，**service 内禁止手写 toEntity/syncEntity/toResponse 等字段拷贝私有方法**。
- **转换器统一收敛在顶层 `converter/` 包**（跨层映射中立地，不属于任何被映射层，避免 controller/persistence 各设 converter 子包造成的反向依赖与"假转换器"）：
  - `converter/OrderEntityConverter`：领域模型 ↔ 持久化实体（componentModel="spring"）。status 枚举 ↔ Integer code 用 `expression` 显式映射；实体侧独有的 id/createdAt/updatedAt/deletedAt 一律 `ignore`。实体 → 领域方向经 `fromEntity` default 方法委托 `Order.restore` 重建。
  - `converter/OrderDtoConverter`：持久化实体 → 响应 DTO（componentModel="spring"；含精简视图 toSimpleDTO：非核心字段 `ignore`，@Data setter 映射下即为 null）。statusDesc 用 `@Named` 限定方法从 status code 派生。**输入侧（请求 DTO → 领域）经 default 方法 `toDomain` 委托领域工厂**（见下）。

## 输入输出口径
- **service 入参为 DTO（域 service 侧 create(OrderCreateReqDTO) 等；查询侧 OrderService 提供 findByOrderNo/page）**：组装与校验在 service 内经 `dtoConverter.toDomain` 委托静态工厂 `Order.create` 承载全部创建校验与默认值（充血模型构造私有，MapStruct 转换器无法直接构造，故 toDomain 以 default 方法挂在 `converter/OrderDtoConverter`，内部委托 `OrderCreateReqDTO#toDomain()`；该 DTO 自带组装方法作为可选组装能力保留）。
- **service 出参一律视图 DTO**：entity → RespDTO 经 `converter/OrderDtoConverter`（MapStruct）。
- service 禁止 import `controller/` 下除出参视图 DTO（顶层 `dto/` 包）以外的任何类型；该约束由 ArchUnit 第 4 条规则守护（`ArchitectureTest#implShouldNotDependOnControllerExceptDto`）。
- **充血模型映射铁律**：领域模型无公共构造器、无 setter，MapStruct 只能"读"不能"写"——凡目标是领域模型的方向必须委托静态工厂（create / restore），凡源是领域模型的方向用 getter 自动映射。
- **restore 重构工厂**：领域模型提供 `public static Order restore(...)`（Javadoc 注明"仅供持久化层重建领域对象，绕过创建校验"），不做创建校验、不生成单号，字段（含 null）原样赋值，status 由调用方经 `OrderStatus.fromCode` 还原后传入；禁止业务代码用它凭空造单。
- **service 入参收顶层 dto/ 的 DTO（2026-10-22 定案，方案 A）**：dto/ 与 controller 平级而非位于 controller 包内，service 对 DTO 的依赖是跨包依赖而非对 Web 层的依赖；HTTP 契约（@Schema/校验注解/toDomain）与业务入口在 DTO 上并存是本项目的有意取舍。ArchUnit 第 4 条对 ..dto.. 的白名单即此定案的守护（将来若引入服务间契约对象或 Cmd 模式，白名单随定案调整）。
- 单号撞唯一键重试：领域对象重新生成单号后 `entityConverter.updateEntity(order, entity)`（@MappingTarget）复用同一实体实例。
- **批量口径（2026-10-22 定案）**：批量请求/响应 DTO 命名 `XxxBatchCreateReqDTO` / `XxxBatchCreateRespDTO`，请求 DTO 唯一字段为 `List<XxxCreateReqDTO>`（`@NotEmpty` + `@Size(max=100)` + `@Valid` 级联触发元素级 JSR-380，class + @Valid 级联在 standalone MockMvc 下实测生效）。批量语义为**原子**：单事务内逐单校验+落库，任一单校验失败（金额非法/渠道非法/商户单号重复）则整批回滚抛 BusinessException——批量下单是同一发起方的一次性操作，部分成功会让调用方对账困难；商户单号重复属业务冲突，整批失败（save 前逐单预检，错误消息带 outTradeNo）；平台单号撞唯一键属技术性冲突，仍走换号重试。service 出参逐单经 Entity → RespDTO 转换器组装完整视图（与查询单接口同口径）。
- MapStruct 依赖：`org.mapstruct:mapstruct`（版本由 pay-parent dependencyManagement 托管），processor 走父 POM annotationProcessorPaths（lombok 在前）；lombok-mapstruct-binding 实测当前组合（class（@Data）+@Builder DTO、@Data 实体、lombok 1.18.32）无需引入。

## Service 规范
- 只做：入参 → 领域工厂 → 业务查重 → 落库（重试）→ 转 DTO 返回；加 `@Transactional(rollbackFor = Exception.class)`。
- 新的状态流转入口（如回调）实现为 controller → service → 领域行为方法 → `entityConverter.updateEntity` 落库。

## 测试
- 领域测试（`service/domain/*Test`）：不 mock、不连库，覆盖校验/默认值/状态迁移/非法迁移。
- service 测试：Mockito mock Repository，断言编排行为。

后续服务照此模板落地。

## DTO 字段扁平化定案（2026-10-23 用户拍板，替代 DTO 继承方案）
- **创建 DTO 独立持有公共字段（无继承、无 @SuperBuilder）**：当前仅 `OrderCreateReqDTO`（Payout/Refund 创建 DTO 已随功能删除），在类内声明 merchantId（@NotNull @Positive）/outTradeNo（@NotBlank @Size(max=64)）/amount（@NotNull @Positive）/notifyUrl（@Size(max=256)）及其 JSR-380 注解与 @Schema，再声明本类型专属字段；类注解统一为 `@Builder @Data @NoArgsConstructor @AllArgsConstructor`。
- **抽象基类已删除**：`dto/OrderCreateReqDTO` 于 2026-10-23 删除，公共字段下沉到具体 DTO；`toDomain()` 保持在各 DTO 内，经本类 getter 读取公共字段。`@EqualsAndHashCode(callSuper=true)` 随继承一并移除（各 DTO 独立 @Data 生成 equals/hashCode）。
- **已知影响**：① 全参构造含全部字段（公共字段在前 + 专属字段），builder 链 API 与字段名保持不变；② JSR-380 对各类自身字段校验，controller 层 @Valid 对具体 DTO 照常生效；③ Jackson 走 setter 反序列化，创建端点 JSON 入参正常。
- **2026-10-23 接口拆分定案**：创建端点按类型拆分，请求体为具体子 DTO；`OrderUnifiedCreateReqDTO` 与策略路由（OrderCreateStrategy 三实现、OrderCreateStrategyContext）均已删除。2026-10-23 代付/退款删除后仅保留 `OrderCreateReqDTO`。
