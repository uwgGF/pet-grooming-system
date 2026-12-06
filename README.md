# 线上宠物洗护预约服务系统 · Spring Boot 版

面向宠物洗护门店的预约管理系统，覆盖宠主下单、系统自动派单、管理员经营分析三类角色。

这是同一项目的 **Spring Boot 实现分支**。业务规则、数据库结构、REST 接口契约、前端页面
与 `main` 分支（手写 `HttpServer` 版）完全一致，替换的只有 Web 层与数据访问的接线方式。

- `main` 分支：Java 17 + JDK 内置 `HttpServer`，手写路由分发与 JSON 解析，零框架
- `springboot` 分支：Spring Boot 3.3 + Spring MVC + JdbcTemplate + HikariCP

同一套 `service` 与 `entity` 代码在两个分支里都能跑，接口返回的 JSON 一字不差，
这正是分层设计的意义所在：换 Web 框架不触碰业务。

![管理员统计](docs/admin-stats.png)

<table>
<tr>
<td width="50%"><img src="docs/booking.png" alt="宠主端 · 浏览项目"><br><sub>宠主端 · 浏览可预约项目</sub></td>
<td width="50%"><img src="docs/orders.png" alt="后台 · 订单管理"><br><sub>后台 · 订单管理（状态下方标注到店签到时间或「未签到」）</sub></td>
</tr>
</table>

---

## 两个分支的对应关系

| 职责 | main（手写版） | 本分支（Spring Boot） |
|---|---|---|
| HTTP 服务 | `com.sun.net.httpserver.HttpServer` | 内嵌 Tomcat（starter-web） |
| 路由 | 14 个 `HttpHandler` + `createContext` | `@RestController` + `@GetMapping/@PostMapping` |
| 请求解析 | 手写 `parseJson` 拆分字符串 | Jackson 反序列化为 `Map` / record |
| 响应拼装 | 手写 `mapToJson` / `listToJson` | 返回对象，序列化交给 Jackson |
| 参数校验 | 每个处理器里手写 `if (x == null)` | `@Valid` + Bean Validation，失败统一 400 |
| 错误处理 | 每个分支 `sendJson(400, ...)` | 抛 `ApiException`，`@RestControllerAdvice` 统一转响应 |
| 数据库连接 | `DriverManager` 每次新建连接 | HikariCP 连接池 |
| 数据访问 | 手写 `PreparedStatement` + `ResultSet` | `JdbcTemplate` + `RowMapper` |
| 建表 | `JdbcUtils.initSchema()` 手动执行 DDL | `schema.sql` 由 Spring 启动时自动执行 |
| 页面托管 | 自己读文件写回响应流 | 放到 `static/`，Spring 自动映射 |
| 启动方式 | `java -cp ... WebMain` | `mvnw spring-boot:run` / `java -jar` |

**与 `main` 的关系**：分层结构、SQL 口径、前端页面骨架一致，但本分支在此之上继续演进，
多了三块 `main` 没有的能力——订单自动流转与模拟支付、token 会话鉴权、密码安全（BCrypt + 复杂度）。
`main` 已冻结为手写实现存档，不回头同步这些改造。

---

## 技术栈

| 层面 | 选型 |
|---|---|
| 语言 | Java 17（运行于 JDK 17+，本地实测 JDK 19） |
| 框架 | Spring Boot 3.3.5 |
| Web | Spring MVC + 内嵌 Tomcat 10 |
| 数据访问 | JdbcTemplate + HikariCP 连接池 |
| 数据库 | MySQL 8.0 / InnoDB / utf8mb4 |
| 参数校验 | Jakarta Bean Validation（`@Valid` / `@NotBlank`） |
| 日志 | SLF4J + Logback（Spring Boot 默认） |
| 构建 | Maven（仓库自带 `mvnw`，无需本机装 Maven） |
| 前端 | 原生 HTML / CSS / JavaScript，单文件 |

---

## 架构

```
@RestController          ← web 层：路由、参数校验、响应拼装
   ↓ 注入
service（@Service）      ← 业务规则：状态机、时段冲突、超时取消、统计
   ↓ 注入
datastore（@Repository） ← JdbcTemplate + RowMapper，SQL 集中在此
   ↓
entity                   ← 实体模型
```

依赖方向单向向下，由 Spring 容器完成装配。控制器不 `new` 任何服务，
`DataStore` 也不认识 HTTP —— 两者的边界比手写版更清楚。

---

## 数据库设计

九张表，字段与索引与 `main` 分支基本一致，由 `src/main/resources/schema.sql` 在启动时创建
（全部 `IF NOT EXISTS`，重复启动不会报错也不会清空数据；从旧版本升级需依次执行
`sql/migration-v5-auto-dispatch.sql` 与 `sql/migration-v6-checkin.sql`）：

| 表名 | 说明 | 关键索引 |
|---|---|---|
| `users` | 三类角色共用，`role` 区分 | `uk_username` 唯一、`idx_role` |
| `service_type` | 洗护分类 | — |
| `service_item` | 洗护项目，`on_sale` 控制上架 | `idx_type`、`idx_on_sale` |
| `technician` | 技师档案，与用户一对一 | `uk_user` 唯一 |
| `appoint_order` | 预约订单（含支付字段、到店签到时间 `checkin_time`） | `uk_active_slot` 唯一、`idx_tech_date_slot`、`idx_status`、`idx_pay_status` |
| `payment` | 支付记录，一单一笔 | `uk_pay_order` 唯一 |
| `service_log` | 服务流水，订单完成时写入 | `uk_log_order` 唯一 |
| `captcha` | 图形验证码，2 分钟过期、一次性消费 | `idx_captcha_expire` |
| `session_token` | 登录会话，48 位 token、2 小时过期 | `idx_token_user` / `idx_token_expire` |

实现要点：

- **时段冲突检测**走 `idx_tech_date_slot (tech_id, appoint_date, time_slot)` 复合索引，
  `SELECT 1 ... LIMIT 1` 命中即返回，不做全表扫描
- **统计全部交给数据库**：计数用 `COUNT`，项目热度与技师单量用 `GROUP BY`，
  分类营收由 `service_log → appoint_order → service_item → service_type` 四表 JOIN 后分组求和
- 验证码校验用 `DELETE ... WHERE code=? AND expire_at>NOW()` 的受影响行数做**原子消费**，
  并发提交同一张码只可能有一个请求成功，不依赖 Java 端加锁
- 所有 SQL 参数化，无字符串拼接
- 主键 `AUTO_INCREMENT`，插入后用 `KeyHolder` 回填到实体

---

## 快速开始

需要 JDK 17 及以上，以及本机可用的 MySQL 8.0。

### 1. 准备数据库

程序会自动建库建表（连接串带 `createDatabaseIfNotExist=true`），但连接账号要先有权限。
用 root 执行：

```sql
CREATE DATABASE IF NOT EXISTS pet_grooming DEFAULT CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'pet_app'@'localhost' IDENTIFIED BY '<你设定的口令>';
GRANT ALL PRIVILEGES ON pet_grooming.* TO 'pet_app'@'localhost';
FLUSH PRIVILEGES;
```

口令自己生成一个（建议 12 位以上、含大小写与符号），下一步填进本机私密配置。

### 2. 本机私密配置（口令不进仓库）

`application.yml` 里不写任何口令：数据库口令与证书库口令都从环境变量
`DB_PASSWORD`、`KEYSTORE_PASSWORD` 读取。在仓库根目录建 `config/secrets.properties`
（`.gitignore` 已排除，不会被提交）：

```properties
db.password=<上一步设定的库口令>
keystore.password=<证书库口令，见「HTTPS 与证书」一节>
```

`run-local.sh` 会读取这个文件并注入环境变量，所以记得给它执行权限：

```bash
chmod +x run-local.sh
```

为什么绕这一层：仓库是公开的，口令写进 `application.yml` 就等于公开；
但项目又要能被人克隆下来就跑，不能要求对方先搭一套密钥管理系统。
所以把口令收在「本机文件 + 环境变量」这一层，代码里只留变量名。

### 3. 运行

```bash
# 打包后用它启动（会自动注入下面那两个环境变量）
./mvnw clean package -DskipTests
./run-local.sh

# 也可以直接用 maven 跑，但要自己带上环境变量
DB_PASSWORD=... KEYSTORE_PASSWORD=... ./mvnw spring-boot:run
```

Windows 下也可以直接双击根目录的 `start.bat`（内部调用 Git Bash 执行 `run-local.sh`，MySQL 设为开机自启则无需手动启动）。

浏览器打开 <https://localhost:8899>

> 服务只监听 HTTPS（自签证书），首次访问浏览器会提示「连接不是私密连接」，
> 因为这张证书是给局域网自用、没有第三方 CA 签名。点「高级」→「继续前往」即可，
> 证书说明见 [HTTPS 与证书](#https-与证书)。

首次启动自动完成：建库建表 → 空库时写入演示数据 → 启动 Tomcat。
已存在数据不会被覆盖，可反复启动。

### 演示账号

账号固定为 `admin` / `user1` / `user2` / `tech1` / `tech2`，**口令不写死在任何地方**：
空库首次启动时随机生成 12 位（含大小写字母、数字、符号，满足下方的复杂度规则），
写入本机 `config/demo-accounts.txt`（已被 `.gitignore` 排除）并打印到启动日志。

```bash
cat config/demo-accounts.txt
```

忘了口令：让管理员在后台「重置密码」，或删掉该账号后重建。
早期版本曾把口令写死在 `DataInitializer` 与本文档里，那批口令已全部轮换作废。

### 密码复杂度规则

设置新密码时（注册、改密码、管理员重置、后台建号、后台改密）统一校验：

- 长度 **8-20 位**
- 必须同时包含 **字母、数字、符号**（如 `! @ # _ -`）
- 不允许空格与中文字符（含全角符号 `！`）

规则集中在 `com.pet.support.PasswordPolicy`，前端 `index.html` 有同名镜像实现，
在输入框下方实时逐条变色提示，合规前不允许提交。

**登录不校验复杂度**，只做哈希比对——否则规则上线前建的账号会被全部锁在门外。

---

## 注册与技师审核

注册页可以选身份，两种身份的落地路径不同：

| 身份 | 注册后状态 | 能否立即登录 | 后续 |
|---|---|---|---|
| 宠主 `OWNER` | `ACTIVE` | 是 | 直接下单预约 |
| 技师 `TECHNICIAN` | `PENDING` | 否，提示「等待管理员审核」 | 管理员通过后转 `ACTIVE`，同时自动建技师档案 |

**为什么技师不能注册即用：** 技师端能看到并操作订单（宠主姓名、电话、服务时段）。
如果谁都能注册成技师，等于把门店业务数据对外开放，还可能出现假技师抢单。
所以技师走「申请 → 审核 → 建档」三步，和真实门店的招聘入职一致。

审核在后台「用户管理」完成：

- 列表顶部汇总待审核申请（有几个、分别是谁），不必逐行找
- **通过审核**：弹窗填擅长项目 → 账号转正 + 自动建技师档案（默认在岗），
  立刻出现在宠主端的可预约技师列表里
- **拒绝**：状态置 `REJECTED` 并保留记录便于追溯，登录时提示「注册申请未通过审核」

状态机：

```
PENDING ──通过──▶ ACTIVE ──禁用──▶ DISABLED
   └────拒绝────▶ REJECTED        （DISABLED 可再启用回 ACTIVE）
```

两条硬规则：`PENDING` / `REJECTED` 的账号不能通过「启用」按钮绕过审核（接口返回 400）；
管理员账号永远不能自助注册（请求带 `role=ADMIN` 直接 403）。

技师账号被禁用后，会从 `/api/technicians` 消失，下单接口也会拒绝把新单派给他 ——
避免「人已经被停用，新预约还继续派过来」。

---

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/captcha` | 图形验证码（返回 `captchaId` + PNG data URL，2 分钟有效） |
| POST | `/api/login` | 登录（需带 `captchaId` / `captchaCode`，`@Valid` 校验账号密码非空） |
| POST | `/api/register` | 注册（需带 `captchaId` / `captchaCode`；`role` 可为 `OWNER`/`TECHNICIAN`，技师落待审核） |
| POST | `/api/logout` | 登出，吊销当前会话 |
| POST | `/api/changepassword` | 修改密码 / 管理员重置 |
| GET | `/api/profile` | 当前登录人资料（不再接受 userId 参数） |
| GET | `/api/items` | 上架洗护项目 |
| GET | `/api/technicians` | 在岗技师 |
| GET/POST | `/api/orders` | 订单查询 / 下单（自动派单）/ 取消 / 开始服务 / 完工并结算 |
| GET/POST | `/api/admin/users` | 用户管理（含技师注册申请的 `approve` / `reject`） |
| GET/POST | `/api/admin/types` | 分类管理 |
| GET/POST | `/api/admin/items` | 项目管理 |
| GET/POST | `/api/admin/technicians` | 技师管理 |
| GET/POST | `/api/admin/orders` | 全量订单管理 |
| GET | `/api/admin/stats` | 经营统计 |

错误响应统一为 `{"success":false,"error":"说明"}`，配合 400 / 401 / 403 / 404 状态码。

### 图形验证码

登录与注册都要先过图形验证码，防止脚本批量试密码、批量注册：

1. `GET /api/captcha` 拿到 `{captchaId, image, expireIn}`，`image` 是 `data:image/png;base64,...`，可直接塞进 `<img src>`；
2. 提交登录 / 注册时把 `captchaId` 与用户输入的 `captchaCode` 一起带上。

规则：有效期 2 分钟、**一次性消费**（校验成功即删除，不能复用）、不区分大小写、输错 5 次作废。
验证码存 `captcha` 表而非内存，同一张码被并发提交时，靠 `DELETE` 的受影响行数保证只有一个请求通过。
本机演示时服务端控制台会打印 `[验证码] <id> = <CODE>`，忘记看图或做自动化测试时可直接取用。

---

## 目录结构

```
pom.xml
mvnw / mvnw.cmd / .mvn/           Maven Wrapper（无需本机装 Maven）
src/main/java/com/pet/
├── PetGroomingApplication.java   启动类
├── DataInitializer.java          空库时写入演示数据
├── entity/                       六个实体（与 main 分支相同）
├── service/                      五个业务类（逻辑与 main 分支相同）
├── datastore/DataStore.java      JdbcTemplate + RowMapper
├── support/MsgUtils.java         业务提示文案
└── web/
    ├── AuthController.java       登录 / 注册 / 登出 / 资料 / 改密
    ├── CatalogController.java    项目与技师列表
    ├── OrderController.java      订单查询与状态流转
    ├── AdminUserController.java  后台用户管理
    ├── AdminCatalogController.java 后台分类 / 项目 / 技师
    ├── AdminOrderController.java 后台订单与经营统计
    ├── AuthInterceptor.java      登录拦截（/api/** 除白名单外要求 token）
    ├── AuthContext.java          当前请求身份（ThreadLocal）
    ├── WebConfig.java            注册拦截器
    ├── OrderViewAssembler.java   订单视图组装
    ├── GlobalExceptionHandler.java 统一异常处理
    ├── ApiException.java         业务异常
    └── Body.java                 请求体取值工具
src/main/resources/
├── application.yml               端口、数据源、连接池、日志
├── schema.sql                    建表语句（启动时执行）
└── static/index.html             前端单页（与 main 分支同一份）
docs/                             界面截图
```

控制台入口（`app.Main` / `MainView`）与课程练习包（`recharge`、`datastructures`、`diary`、
`filemanager`、`voting`、`notepad` 等）不在本分支：它们与 Web 无关，且 `recharge` 依赖 SQLite，
混进 Maven 构建会拖入不必要的依赖。这些都留在 `main` 分支。

---

## 为什么保留两个分支

课程设计里几乎人人都是 Spring Boot。手写版能回答「Servlet 之外，一个 HTTP 服务到底由
哪些部分拼起来」——路由怎么匹配、JSON 怎么拼、线程模型是什么；框架版能对上招聘要求里的
关键词。

两套实现共用同一份业务代码，这件事本身比任何形容词都有说服力：**换框架只动最外一层。**

---

## 密码安全

密码**不存明文**，统一用 BCrypt 加盐哈希（`spring-security-crypto` 的 `BCryptPasswordEncoder`，cost=10）：

| 位置 | 处理 |
|---|---|
| 注册 / 后台新增用户、技师 | `PasswordHasher.encode()` 后才入库 |
| 修改密码 / 管理员重置 | 同上，且先校验原密码（走 `matches`） |
| 登录 | `matches()` 比对；命中后不落明文 |
| 存量明文数据 | 启动时 `PasswordMigrationRunner` 扫描并就地升级为哈希，幂等可重复启动 |
| 实体 `toString` | 密码固定输出 `***`，避免随日志泄露 |

选 BCrypt 而不是 MD5/SHA 的理由：自带随机盐（同样密码每次哈希都不同，撞库表失效）、
计算成本可调（单次约 50~100ms，暴力枚举代价被抬高几个数量级）。
`password` 列长度 64，正好容纳 60 字符的 BCrypt 串。

演示账号的明文口令见上方「演示账号」表，库里一律是 `$2a$10$...` 哈希，两者不可互推。

---

## 登录会话（token 鉴权）

密码哈希解决的是「数据库被拖走后能否还原密码」，**解决不了「谁能调后台」**。
所以对外接口做了一层会话凭证：

| 项 | 做法 |
|---|---|
| 签发 | `POST /api/login` 校验通过后，服务端用 `SecureRandom` 生成 48 位十六进制 token，写 `session_token` 表 |
| 携带 | 之后每个请求带 `X-Token` 头；**只认请求头**，URL 参数里的 token 无效 |
| 校验 | `AuthInterceptor` 拦 `/api/**`，除白名单外一律要求有效 token |
| 身份 | 控制器从 `AuthContext` 取当前用户，**完全不信任请求体里的 `userId` / `techId` / `adminUserId`** |
| 有效期 | 2 小时；剩余不足 30 分钟时一次请求自动续期（最多每 1.5 小时写一次库） |
| 吊销 | 登出删当前会话；改密踢掉该用户其它会话（保留当前）；管理员重置/禁用/删除用户则全部踢掉 |

白名单只有 5 个，都是「不让匿名访问就永远进不来」或公开信息：

```
/api/captcha  /api/login  /api/register  /api/items  /api/technicians
```

为什么把校验放拦截器而不是每个控制器里：新加接口默认是关着的，
忘记加鉴权的后果是访问不了，而不是裸奔。

**越权防护**分三层，缺一层都能被绕过：

1. 路径层：没 token → 401（拦截器）
2. 角色层：登录了但不是管理员 → 403（`AuthContext.requireAdmin()`）
3. 数据层：管理员也不能替宠主下单；宠主只能取消自己的单；技师只能操作派给自己的单

会话存库而不是放内存：重启不掉线、多实例一致、可随时吊销。
过期判断用数据库 `NOW()`，不受各机器时钟差异影响。

---

## 订单自动流转与模拟支付

宠主提交预约后不需要技师手动点「接单」：系统立即派单，之后按预约时间自动推进状态，
技师确认到店后按项目价结算并写入流水。

```
CONFIRMED ──到开始时间──▶ IN_SERVICE ──到结束时间──▶ COMPLETED（自动结算）
    │    │                     │
    │    │                     └──技师点「完成服务」──▶ COMPLETED（提前结算）
    │    └──到结束时间仍无签到──▶ NO_SHOW（爽约：不扣款、不计流水、释放时段）
    └──开始前取消──▶ CANCELLED
```

| 时机 | 动作 | 实现位置 |
|---|---|---|
| 提交预约 | 校验通过后直接以 `CONFIRMED` 落库（下单即派单） | `AppointOrderService#book` |
| 到开始时间 | `CONFIRMED → IN_SERVICE`（只改状态，不代替技师签到） | `autoAdvanceOrders`（每 20 秒） |
| 技师点「顾客已到店，开始服务」 | 写 `checkin_time` + `CONFIRMED → IN_SERVICE` | `startOrder` |
| 到结束时间 | 已签到 → `IN_SERVICE → COMPLETED`，扣款、写流水 | `autoAdvanceOrders` |
| 到结束时间仍无签到 | `CONFIRMED → NO_SHOW`，**不扣款** | 同上 |
| 技师提前完工 | `IN_SERVICE → COMPLETED`，立即结算 | `completeOrder` |
| 完工但未支付 | 补偿扫描重试结算 | `retryUnpaidCompleted` |
| 历史 `PENDING` 单 | 未到期自动接单，已过时段关闭 | `autoAdvanceOrders` |

**同一技师同一时段只能有一单。** `appoint_order.active_slot` 是生成列：
有效状态（`PENDING` / `CONFIRMED` / `IN_SERVICE`）时拼成 `技师|日期|时段`，其余为 `NULL`
（`NULL` 不参与唯一性）。并发下单时由 `uk_active_slot` 唯一索引裁决，后到者收到
「该时段刚被更早提交的预约占用（先到先得）」。这是数据库层的结论，不依赖 Java 端加锁。
爽约与取消一样不占位，时段会自动释放给其他人。

**支付是模拟的。** `PaymentService#charge` 生成 `MOCK` 开头的交易号并落 `payment` 表，
订单上同时记 `payment_status` / `pay_amount` / `pay_method` / `pay_time`。
接入真实渠道时只改这一个类：下单返回支付链接、回调校验签名后再调 `markPaid`，
订单与流水结构不用动。

**结算幂等。** 三处兜底，缺一处就可能重复扣款或重复记流水：

1. `UPDATE ... WHERE order_status='IN_SERVICE'` 的受影响行数，只有抢到状态迁移的那次才继续
2. `payment.order_id` 唯一索引，同一订单只能有一条支付记录
3. `service_log.order_id` 唯一索引，同一订单只能入账一次

### 完工判定：谁说了算

「订单完成」和「扣款 + 入账」是同一个动作，三个入口都能触发，谁先到谁生效：

| 触发方式 | 谁触发 | 作用 |
|---|---|---|
| 预约时段结束 | 系统（定时任务，20 秒一轮） | 兜底：已确认到店但没人点完成的单，到点自动结账 |
| 技师点「完成服务并结算」 | 技师 | 提前完工提前结账，不必等到时段末尾 |
| 后台把订单状态改为「已完成」 | 管理员 | 异常处理：技师忘点、顾客提前离店、设备故障 |

也就是说，**「时间到了自动完成」是兜底而不是唯一标准**：只要有人确认服务已发生，
就以人工为准，时间判断负责兜住没人管的情况。注意这个兜底有前提——到点时会先看
有没有 `checkin_time`，没有就判爽约而不是扣款（见下一节）。三者不会冲突：
条件更新只允许一个成功，另外两处会收到「订单状态已被其他操作改变」，不会重复扣款。

之所以把「状态迁移」和「结算」绑在同一次执行里，是为了避免出现「已完成但没有流水」
这种对不上账的中间态。真要做到强一致，应把这三张表的写入包进一个事务（见「已知限制」）。

### 到店签到与爽约

「时段结束就完工扣款」只在顾客真的来了时才成立。顾客没来（no-show）时，技师白等一小时、
顾客还被扣一笔钱，双方都会投诉。所以 `appoint_order` 上加了 `checkin_time`——

它是**「按时完工」与「判爽约」的分水岭**：

| `checkin_time` | 时段结束时的判定 | 资金影响 |
|---|---|---|
| 有值（技师确认过到店） | `COMPLETED` + 结算 | 扣款、写流水、计入营收 |
| 为 `NULL`（没人确认到店） | `NO_SHOW` | 不扣款、不写流水、不计营收、释放时段 |

几个刻意的设计取舍：

- **签到与开工是同一个按钮**，不是两个。让技师点两次，一定会有人漏点第二次，
  而漏点签到的代价（判爽约、不结算）不该由一次漏点承担。
- **技师点「完成服务」也会补写签到时间**。能走到完工，就说明顾客确实到店了，
  不该因为前面漏点而留下「已结算但未签到」的矛盾数据。
- **爽约可以人工改判**。顾客其实来了、技师忘了点，管理员在后台把该单改为「已完成」，
  走 `adminComplete` 补结算——这样判爽约不是不可挽回的一刀切。
- **爽约不等于取消**。取消是顾客主动放弃，爽约是没人到场，两者在统计里分开计数，
  不然经营数据的口径会糊掉。

后台订单页会在状态下方标注「到店 16:19」或红色的「未签到」，爽约单在宠主端显示
「未到店 · 未扣款」并提示联系门店核实——把「没扣钱」讲清楚，比只给一个状态标签重要。

---

## HTTPS 与证书

服务**只监听 HTTPS**（`8899`），明文端口不再开放。

为什么不同时开 `http://` 再 301 跳转：只要那个明文端口还在，就一定会有请求
「以为走的是加密链路」而实际裸奔——密码、会话 token、图形验证码全在里面。
让 `http://` 直接连不上，比让它自动跳转更能暴露配置错误。实测明文请求会收到
`400 Bad Request: This is not a TLS port`。

### 证书结构：本地 CA + 服务端证书

`src/main/resources/keystore.p12` 里装的不是一张孤零零的自签证书，而是一条两级链：

```
Pet Grooming Local CA（本地根证书，自签，CA:true）
    └── CN=10.200.139.156（服务端证书，SAN 含 IP / 127.0.0.1 / localhost）
```

这么做的原因很实际：**只要设备信任了这张根证书，以后换 IP、换机器、证书续期，
重新签一张就行，不用让每台手机再装一次**。如果直接用单张自签证书当服务端证书，
每次重签都得重新导入一遍，设备越多越麻烦。

根证书公钥放在 `certs/pet-ca.cer`，同时拷了一份到 `src/main/resources/static/pet-ca.crt`，
所以可以直接从服务上下载：<https://10.200.139.156:8899/pet-ca.crt>
（Spring 会自动带上 `application/x-x509-ca-cert` 类型，安卓的证书安装器认这个 MIME）。

**根证书私钥 `certs/pet-ca.p12` 不进仓库**（已在 `.gitignore` 里）。这不是洁癖：
谁拿到这份私钥，就能签发任何域名的证书并让你的设备无条件信任。它只该待在这台机器上。

### 让浏览器不再报警：把根证书装到设备上

浏览器报警的原因是「这张证书的签发者不在我的信任列表里」，而不是加密没生效。
把 CA 装进系统信任列表，地址栏就会变成正常的锁。分三种设备：

**Windows（Edge / Chrome 共用系统证书库）**

1. 下载 `certs/pet-ca.cer`（或访问服务上的 `/pet-ca.crt`）
2. 双击 → 安装证书 → 存储位置选「**本地计算机**」→ 下一步
3. 选「将所有的证书都放入下列存储」→ 浏览 → **受信任的根证书颁发机构** → 确定
4. 完成，弹「安全警告」点「是」；**完全关闭浏览器再打开**（Chrome 有证书缓存）

   命令行等价做法（当前用户，不需要管理员）：`certutil -user -addstore Root certs\pet-ca.cer`

   需要撤销时：`certutil -user -delstore Root "Pet Grooming Local CA"`
   （证书 SHA1 指纹 `06:2C:DE:39:9C:C1:B7:92:2C:AE:D0:ED:91:BF:86:CF:43:03:A1:FB`）

**Android**

1. 手机上打开 <https://10.200.139.156:8899/pet-ca.crt> 下载（首次仍会提示不安全，先「继续前往」）
2. 设置 → 安全 → 加密与凭据 → 安装证书 → **CA 证书** → 选刚下载的文件
   （不同品牌路径略有差异，小米在「密码与安全」、华为在「安全 → 更多安全设置」）
3. 系统会要求设置锁屏密码/PIN，按提示设置（安卓强制要求，否则不允许装 CA）
4. 关掉浏览器重开，地址栏锁标正常

**iOS / iPadOS**

1. Safari 打开 <https://10.200.139.156:8899/pet-ca.crt> → 允许下载配置描述文件
2. 设置 → 已下载描述文件 → 安装（需要输入锁屏密码）
3. **关键一步**：设置 → 通用 → 关于本机 → **证书信任设置** → 打开
   「Pet Grooming Local CA」的开关。不做这步，证书装了也不生效
4. 重开 Safari

装完可以用 `curl --cacert certs/pet-ca.cer https://10.200.139.156:8899/` 自测：
返回 200 而不是证书错误，说明信任链成立（Windows 自带的 curl 走 schannel，会因
本地 CA 没有吊销列表报 `CERT_TRUST_REVOCATION_STATUS_UNKNOWN`，加 `--ssl-no-revoke`
即可，浏览器不受此影响）。

### 重签一张服务端证书

换了局域网 IP 或证书快过期时，只重签服务端证书，根证书不动、设备不用重装：

```bash
# 1) 生成新的服务端密钥与请求（也可以沿用现有 keystore 里的私钥）
keytool -genkeypair -alias pet-grooming -keyalg RSA -keysize 2048 -storetype PKCS12 \
  -keystore src/main/resources/keystore.p12 -storepass <证书库口令> \
  -dname "CN=10.200.139.156, OU=IT, O=PetGrooming, C=CN"

# 2) 由本地 CA 签发，SAN 换成新的 IP
keytool -certreq -alias pet-grooming -keystore src/main/resources/keystore.p12 \
  -storepass <证书库口令> -file certs/server.csr
keytool -gencert -alias pet-ca -keystore certs/pet-ca.p12 -storepass <CA 库口令> \
  -infile certs/server.csr -outfile certs/server.cer -rfc -validity 3650 \
  -ext SAN=IP:10.200.139.156,IP:127.0.0.1,DNS:localhost \
  -ext EKU=serverAuth -ext KU=digitalSignature,keyEncipherment

# 3) 导入（先 CA 后服务端证书，顺序不能反）
keytool -importcert -alias pet-ca -keystore src/main/resources/keystore.p12 \
  -storepass <证书库口令> -file certs/pet-ca.cer -noprompt
keytool -importcert -alias pet-grooming -keystore src/main/resources/keystore.p12 \
  -storepass <证书库口令> -file certs/server.cer
```

如果连根证书也重新生成了（比如私钥丢了），设备必须重新安装一次新的根证书。

### 为什么公网不能用这套

本地 CA 只对「你亲手装过它的设备」有效。要让任意访客都看到正常锁标，必须用
公共 CA 签发的证书：Let's Encrypt 免费但**只给域名签发，不给纯 IP**，
所以正式上线前得先有域名并解析到服务器。内网自建 CA 是演示期的合理折中，
不是上线方案。

### 换成正式证书时改哪里

`application.yml` 里三行：`key-store`（改成你的证书路径）、`key-store-password`、
`key-alias`。如果用 `.jks` 而不是 `.p12`，把 `key-store-type` 改成 `JKS`。

---

## 已知限制

- **证书只对装过根证书的设备有效**：已加密，但未装根证书的设备仍会警告；对外服务需换成公共 CA 签发的证书（见上一节）
- **无 CORS 白名单与限流**：当前只在本机 / 局域网演示，未做接口级频率限制
- **支付是模拟渠道**：不接微信/支付宝，扣款不产生真实资金流；退款、对账、异步回调均未实现
- 完工与结算跨三张表（订单状态、支付、流水），未加 `@Transactional`；靠条件更新 + 唯一索引 + 补偿扫描保证最终一致，而不是强事务
- 自动流转由单机定时任务驱动（每 20 秒），多实例部署会重复扫描（不会重复结算，但会重复查询）
- **签到靠技师自觉**：系统无法区分「顾客真没来」和「顾客来了但技师忘点签到」，
  两者都会落成爽约（区别是后者可由管理员改判补结算）。真实门店应加顾客扫码签到、
  设备核销或前台确认，把举证责任从技师单方转移到双方
- 列表接口全量返回，未做分页
- 后台仅做角色判断，未引入 RBAC
- `service` 层沿用控制台版的文案与 `System.out` 提示，Web 端以返回值判断成败
