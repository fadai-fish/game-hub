# GameHub

面向游戏玩家的个性化推荐与智能交互平台，同时是一个系统学习 Java 后端工程的项目。
规划见 [PRD](docs/PRD.md)、[技术架构](docs/ARCHITECTURE.md) 与 [开发路线](docs/ROADMAP.md)。

## 技术栈

| 层次 | 选型 |
| --- | --- |
| 应用 | Java 21、Spring Boot 3.5、Maven、MyBatis-Plus |
| 数据 | MySQL 8.4（Docker Compose）、Flyway |
| 认证 | JWT（JJWT，HS256）、BCryptPasswordEncoder、统一认证 Filter |
| 前端 | 原生 HTML / CSS / JS 静态页面 |
| 测试 | JUnit 5、Spring Boot Test（集成测试直连真实接口） |

## 快速开始

前置要求：JDK 21+、Maven 3.9+、Docker 与 Docker Compose。

```bash
# 1. 准备本地凭据（首次）
cp .env.example .env

# 2. 启动 MySQL（自动创建 game_hub 库）
docker compose up -d

# 3. 启动应用
mvn spring-boot:run
```

启动后访问 <http://localhost:8080>。首次启动时 Flyway 会自动建表并写入演示数据
（12 个虚构游戏、16 个标签），无需手工执行 SQL。

浏览器中注册一个账号（用户名 3-32 位字母/数字/下划线，密码 8-64 位），即可浏览、
搜索、筛选和查看游戏详情。

## 环境变量

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_USERNAME` | `gamehub` | 应用数据库用户名 |
| `DB_PASSWORD` | `gamehub123` | 应用数据库密码 |
| `DB_ROOT_PASSWORD` | `root123` | MySQL root 密码 |
| `JWT_SECRET` | 开发默认值 | HS256 签名密钥，**生产必须替换**为至少 32 字节的随机值 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `game_hub` | 数据源地址（可选覆盖） |

`.env` 不入库；`application.yml` 中的开发默认值仅用于本地。

## 测试

```bash
mvn test
```

当前 44 个集成测试，覆盖认证安全边界（令牌篡改、异密钥、过期、归属校验）、
目录接口（筛选、排序白名单、分页上限、错误码）、静态页面与请求追踪头。

## API 概览

统一响应：`{ "code": 0, "message": "OK", "data": ... }`，`code` 非 0 为业务错误码；
每个 `/api/**` 响应都带 `X-Request-Id` 头，便于与日志对照。

### 认证

| 接口 | 说明 |
| --- | --- |
| `POST /api/auth/register` | 注册并返回 Access Token |
| `POST /api/auth/login` | 登录并返回 Access Token |
| `POST /api/auth/logout` | 无状态退出（需有效令牌，客户端丢弃令牌） |
| `GET /api/me` | 当前用户信息（身份只来自令牌） |

请求头：`Authorization: Bearer <token>`。退出前令牌在有效期内仍可通过校验（已知取舍）；
注册、登录、`GET /api/games*`、`GET /api/tags` 为公开路径。

### 游戏目录

| 接口 | 说明 |
| --- | --- |
| `GET /api/games` | 列表；参数 `q`、`tagId`、`platform`、`minPrice`、`maxPrice`、`sort`（`rating` 默认 / `favorite` / `price_asc` / `price_desc` / `newest`）、`page`、`size`（≤50） |
| `GET /api/games/{id}` | 详情（含描述与标签） |
| `GET /api/tags` | 全部标签 |

## 项目结构

```
src/main/java/com/gamehub/
├── common/      统一响应、异常处理、JWT 与认证 Filter、请求追踪、配置
├── user/        注册 / 登录 / 当前用户
└── catalog/     游戏列表、筛选、详情、标签
src/main/resources/
├── db/migration/   Flyway 迁移与演示数据
└── static/         列表、登录、详情页面
```

## 数据说明

演示游戏条目为项目自建虚构数据（见 `V2__seed_data.sql` 注释），仅用于开发与演示，
不依赖任何外部游戏接口。后续性能评测使用独立的可复现合成数据。
