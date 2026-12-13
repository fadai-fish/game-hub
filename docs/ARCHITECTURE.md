# GameHub 技术与架构设计 V1.0

## 1. 总体架构

采用 Java 模块化单体；HTTP REST API 为主，智能对话使用 SSE。后台消费者可独立进程运行，复用同一业务代码和数据库，无需拆分微服务。

| 层次 | 技术选型 |
| --- | --- |
| 应用 | Java 21、Spring Boot 3、Maven、MyBatis-Plus |
| 认证 | JWT（JJWT，HS256）、BCryptPasswordEncoder、统一认证 Filter；不引入完整 Spring Security |
| 数据 | MySQL 8 / InnoDB、Flyway |
| 缓存 | Redis、Caffeine、Redisson |
| 异步 | RocketMQ、Transactional Outbox、Spring Scheduling |
| 智能交互 | LLM Tool Calling、SSE |
| 部署与验证 | Docker Compose、简单 Web 前端、JUnit、JMeter |

初始化时选用兼容稳定版本，按阶段引入中间件，不一次性接入。

```mermaid
flowchart TD
    UI[Web 前端] --> API[REST API / SSE]
    API --> S[核心业务服务]
    API --> A[智能对话]
    A --> S
    S --> L1[Caffeine 公共数据缓存]
    L1 --> R[Redis]
    R --> DB[(MySQL)]
    S --> R
    S --> DB
    DB --> O[Outbox 投递器]
    O --> MQ[RocketMQ]
    MQ --> W[后台消费者]
    W --> S
```

按 user、catalog、behavior、recommendation、ranking、guide、chat、job 划分业务模块，内部使用 Controller / Service / Mapper 分层；公共模块仅负责配置、异常、日志等基础能力。

## 2. 数据与接口

| 表 | 核心字段及约束 |
| --- | --- |
| users | id、username（唯一）、password_hash、behavior_version |
| games | id、name、description、platform、price、rating_sum、rating_count、favorite_count、data_version、updated_at |
| tags / game_tags | 标签及关联；关联键唯一 |
| user_ratings | user_id、game_id、score、updated_at；联合唯一键 |
| user_favorites | user_id、game_id、created_at；联合唯一键 |
| user_play_records | user_id、game_id、play_minutes、updated_at；联合唯一键 |
| user_profiles | user_id、behavior_version、weights |
| outbox_events | event_id、type、payload、status、next_retry_at |
| async_jobs | job_key（唯一）、status、attempts、lease_until、lease_token、next_retry_at、last_error |
| guides | id、game_id、title、content、source_url |

| 接口 | 用途 |
| --- | --- |
| POST /api/auth/register、/api/auth/login | 注册登录 |
| POST /api/auth/logout、GET /api/me | 退出登录（客户端丢弃令牌）、当前用户信息 |
| GET /api/games、/api/games/{id} | 列表与详情 |
| PUT /api/me/ratings/{gameId} | 设置评分 |
| PUT /api/me/favorites/{gameId}、DELETE 同路径 | 收藏与取消 |
| GET /api/me/favorites、/api/me/ratings | 个人行为查询 |
| PUT /api/me/play-records/{gameId} | 设置累计游玩时长 |
| GET /api/recommendations、/api/rankings | 推荐与榜单 |
| GET /api/guides、POST /api/chat | 攻略与智能对话 |

`GET /api/games` 查询参数：`q`（名称模糊搜索，≤50 字符）、`tagId`、`platform`、`minPrice` / `maxPrice`（非负）、`sort`（白名单：`rating` 默认 / `favorite` / `price_asc` / `price_desc` / `newest`）、`page`（默认 1）、`size`（默认 20，上限 50）。错误码：排序不在白名单 40002、价格区间倒置 40003、游戏不存在 40401、参数非法 40001。

所有 /api/** 请求先经 RequestIdFilter 生成或透传 `X-Request-Id`（客户端传入值需匹配 `[A-Za-z0-9-]{8,64}`，否则重新生成；写入日志 MDC 并回显响应头），再经统一认证 Filter 解析 Bearer Token；服务端认证上下文确定用户身份，业务接口不接受客户端提交的用户标识；参数校验、分页上限、排序白名单、统一异常响应。按阶段建立数据表。

### 认证与令牌（第一阶段）

- 令牌：JWT Access Token，HS256 签名，由 JJWT 签发与解析，不自行实现签名算法。声明确认 `sub`（用户 ID）、`username`、`jti`、`iat`、`exp`；默认有效期 2 小时，可配置。密钥通过 `JWT_SECRET` 环境变量注入，长度不低于 256 位；开发默认值仅用于本地。
- 密码：使用 `BCryptPasswordEncoder` 哈希与校验；明文密码不落库、不写日志。
- 认证入口：统一的 Servlet Filter（`OncePerRequestFilter`）覆盖 `/api/**`；`/api/auth/register`、`/api/auth/login` 以及 `GET /api/games*`、`GET /api/tags` 为公开路径。Filter 依次校验请求头格式、签名与有效期，成功后把当前用户放入请求上下文；失败统一返回 401 JSON。
- 归属校验：业务接口只使用令牌解析出的用户身份，忽略客户端传入的 userId 等标识；`/api/me` 只返回令牌对应用户。后续阶段的个人行为接口沿用同一规则。
- 退出登录：无状态设计，初版不维护服务端黑名单，客户端丢弃令牌即为退出；被丢弃的令牌在过期前仍能通过校验，这是已接受的取舍。若后续需要即时失效，按 `jti` 在 Redis 建黑名单。
- 客户端存储：Access Token 存于 `sessionStorage`（关闭标签页即清除，缩短泄露窗口），每次请求通过 `Authorization: Bearer` 头携带；令牌不放入 URL、query 或日志。前端以 CSP（仅允许同源脚本）与输出转义降低 XSS 风险；生产环境必须启用 HTTPS。相比 `localStorage`，`sessionStorage` 减少了持久化泄露面；相比 HttpOnly Cookie，选择了实现直观、适配 SSE 的方案，XSS 防护依赖前端纪律。
- SSE 兼容：原生 `EventSource` 无法设置请求头，第八阶段的流式对话使用 `fetch` + `ReadableStream` 携带 `Authorization` 头并解析 SSE 帧；禁止将令牌放入 URL 参数。
- 范围：初版不引入 Refresh Token、Redis 令牌黑名单与 RBAC；令牌过期或无效时返回 401，客户端重新登录。

## 3. 事务与并发一致性

用户行为采用设置目标状态语义；状态未改变则直接返回。对同一用户的行为更新通过用户行锁串行化，读取旧状态后使用联合唯一约束及 Upsert/删除。事务内按差值原子更新游戏评分总和、评分人数或收藏人数，递增行为版本，并在异步阶段写入 Outbox。相关游戏 data_version 同步递增。

平均评分由总和与人数计算；事务中不调用远程服务。统一锁顺序，死锁有限重试。数据库是事实来源，缓存不承担唯一存储。用户行为版本与统计只能随事务成功提交。

## 4. 推荐与版本化缓存（E01）

使用标签、平台等内容特征，按评分、收藏及游玩时长加权生成用户兴趣画像，计算相似度并返回 Top-N；规则和权重配置化，不训练模型。无行为时返回热门推荐。

缓存键：`recommend:{userId}:{behaviorVersion}:{modelVersion}:{filterHash}`。filterHash 来自规范化筛选条件、Top-N；算法权重变化提升 modelVersion。

读取当前版本后查询 Redis；未命中使用同键 Redisson 回源锁，获得锁后再次查询，按一致的用户行为快照计算。有限等待、所有权校验、TTL 随机抖动。发布前检查版本，版本变化时有限重试；旧版本只能写入旧键，不覆盖新版本。旧键由 TTL 清理。画像滞后时基于当前行为快照同步生成；Redis 不可用时限并发直接计算，超限返回可重试错误。

一致性边界：推荐结果对应请求观察到的已提交版本，不保证与响应期间发生的新行为线性一致；不得把已知旧结果标为新版本。

## 5. 可靠异步任务（E03）

行为事务与 Outbox 事件原子提交，事件包含 eventId、userId、behaviorVersion。投递器定时扫描待发送事件，发送 RocketMQ 并收到确认后标记成功；发送后未标记时允许重投。

消费者以用户、行为版本、任务类型组成唯一 job_key，任务状态 PENDING / RUNNING / SUCCESS / FAILED。原子领取时写入租约与领取令牌。先更新画像，再预热默认推荐；过期版本安全跳过，画像按版本条件更新，推荐按版本写键。成功后确认消息。重复消息不重复产生副作用，RUNNING 不视为已完成。

每个任务最多执行三次（含首次），退避重试；租约超时由定时恢复程序重新领取，最终失败保留原因并支持人工处理。任务状态提交校验令牌；可持久化的副作用与完成状态尽量同事务提交，缓存写入按版本幂等。MQ 与任务表不各自维护独立重试预算；以数据库任务状态为准。Outbox 投递失败独立重试，避免事件丢失。

## 6. 公共热点多级缓存（E02）

游戏详情、标签与榜单使用 Caffeine → Redis → MySQL（榜单可由数据库统计重建）。先实现 Redis Cache Aside，再增加本地缓存。本地容量有上限、TTL 短于 Redis；空值短期缓存、随机过期及热点互斥重建。

数据库提交后失效共享缓存，并通过 Redis Pub/Sub 通知各实例失效本地缓存；Outbox 事件补偿失效失败。游戏详情使用 data_version 与 Redis 版本标记限制旧值回填，共享缓存写入需原子校验；本地缓存拒绝已知旧版本。通知丢失依赖短 TTL 及重读兜底，明确接受最终一致性；不承诺强一致。保留版本标记的生命周期需覆盖在途重建任务，避免删除缓存时丢掉版本屏障。

个性化推荐仍采用 Redis 版本化缓存，不强制加入本地缓存。

## 7. 查询、榜单与智能交互（E04）

按实际查询设计索引，例如个人历史的 user_id + updated_at + id。使用 EXPLAIN ANALYZE 识别一个代表性游戏筛选慢查询，根据计划决定联合索引、查询改写或分页优化，不盲目增加索引。

榜单由已提交的评分、收藏统计定期生成 Redis ZSet，临时键构建后原子替换，单任务控制并发刷新，可从数据库重建。

攻略先用数据库关键词检索并返回来源；不引入向量数据库。智能对话通过只读工具调用既有服务，最多两轮工具决策、六次工具调用，有限历史与本轮偏好，超时或预算耗尽时结束并说明结果限制；模型异常不影响普通接口。

## 8. 评测与指标采集

仅使用 JMeter、JUnit、EXPLAIN ANALYZE、应用日志及必要计数器；无额外评测平台。记录 requestId、任务 ID、版本、耗时、命中/回源次数与结果，避免记录密钥和隐私信息。

### E01 推荐缓存

- 同一合成账号、20 条固定查询：冷、热缓存各 2000 次请求。冷组保证每次被测请求未命中（清理操作不计入请求耗时），热组预热后测量；记录 P95、P99、成功率。
- 8 并发、预热后 16000 次请求：记录吞吐量、P95、成功率；预热请求不计入正式样本。
- 同一失效键 32 并发，对照有/无回源锁，统计实际推荐计算次数；使用并发屏障，使请求确实重叠。
- 新旧版本竞争仅做正确性验证，不另做大规模评测。

### E02 多级缓存

同一游戏详情接口，比较直接 MySQL、Redis 单级缓存、Caffeine + Redis 两级缓存。固定合成数据、热点访问分布、并发量与测量时长；记录 QPS、P95、Redis 访问量、MySQL 回源次数、错误率。每请求访问量也需归一化，避免不同吞吐量导致误判；单独验证两个实例的缓存失效。

### E03 可靠异步任务

同样的用户行为与推荐计算负载，对照同步完成画像/推荐更新与异步提交任务，记录用户行为接口 P95 及从行为提交到目标版本推荐可用的耗时；记录任务完成率，避免只看响应速度而忽略积压。

使用固定小批任务覆盖重复投递、Worker 中断、暂时失败和 Outbox 发送失败。记录受故障影响任务数、最终恢复数、恢复率、重复业务副作用次数。恢复率分母为受故障影响且预期可恢复的唯一任务数；任务成功率分母为提交的唯一任务数。按实际三次执行上限和租约策略验证，不要求人为扩大规模。

### E04 慢查询

使用可复现合成数据（可从 1 万或 10 万记录开始），固定参数与数据分布，选择一个真实出现瓶颈的查询；保存优化前后 SQL、索引和 EXPLAIN ANALYZE，记录 SQL 耗时、实际扫描行数。保持正常基础索引，不故意构造劣质基线。

### 统一实验规范

固定硬件、应用版本、数据库数据、并发设置与请求分布；预热与正式样本分开；重要性能对照重复三次，记录各轮结果及中位数。QPS 为成功完成请求数/测量秒数，并同时报告错误率；P95 基于成功请求耗时。保留压测配置、原始输出与数据生成参数。性能改善以实测为准，不照抄参考项目指标。

## 9. 部署与必要验证

Docker Compose 管理依赖；环境变量管理数据库连接、JWT 密钥（如 `JWT_SECRET`）与凭据。核心集成测试与各阶段验收见 [开发路线](ROADMAP.md)。不增加 Kafka、Canal、复杂监控或独立评测服务作为首版必需组件。
