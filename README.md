# 线上宠物洗护预约服务系统

> **本分支为手写实现存档，已冻结，不再继续维护。**
>
> 它保留了完全不依赖框架的原始形态：JDK 内置 `HttpServer` 手写路由与参数校验、
> 手写 JSON 序列化、`javac` 直接编译、静态方法构成的数据访问层。
> 用途是留存分层设计与底层实现，**不建议部署到任何可被他人访问的环境**。
>
> 已知安全问题（刻意保留原貌，未在本分支修复）：
>
> - 管理员接口的身份完全来自前端传入的 `adminUserId`，伪造该参数即可取得管理员权限
> - 用户密码明文存储、明文比对
> - 无会话凭证、无过期与吊销机制，接口无频率限制
> - 下单时的时段冲突为「先查后插」，并发下可产生重复预约
>
> 已完成安全加固（图形验证码 + BCrypt 密码哈希 + token 会话鉴权 + 唯一索引防并发）
> 并迁移到 Spring Boot 3 的版本见 **`springboot` 分支**。部署、演示与答辩请使用该分支。

---

面向宠物洗护门店的预约管理系统，覆盖宠主下单、技师接单、管理员经营分析三类角色。
后端使用 **Java 17 + MySQL 8.0**，REST 接口层基于 JDK 内置的
`com.sun.net.httpserver.HttpServer` 手写路由分发、参数校验与角色鉴权；
前端为原生 HTML / CSS / JavaScript 单页，无 CDN 引用。

课程设计作品，独立完成全部设计、编码与联调。

**管理员 · 经营统计**（数据由 MySQL 聚合查询直接返回）

![管理员统计](docs/admin-stats.png)

**管理员 · 订单管理**

![订单管理](docs/orders.png)

**宠主 · 洗护项目与预约**

![宠主预约](docs/booking.png)

---

## 功能概览

**宠主端**
- 注册 / 登录、查看个人资料、修改密码
- 浏览洗护分类与项目、按项目筛选可预约技师
- 选择时段下单、查看订单状态、取消未开始的订单

**技师端**
- 查看分配给自己的订单，接单 / 开始服务 / 完成服务

**管理员端**
- 用户、分类、项目、技师四类基础数据维护
- 全量订单查询与状态干预
- 经营统计：系统总览、项目热度、技师接单量、分类营收

### 订单状态机

```
待接单 ──接单──> 服务中 ──完成──> 已完成 ──> 生成服务流水
   │                │
   └──取消──────────┴──> 已取消
```

下单时校验同技师时段冲突，超时未接单自动取消；订单完成即写入服务流水表，供统计模块聚合。

---

## 技术栈

| 层面 | 选型 |
|---|---|
| 语言 | Java 17 |
| HTTP 服务 | `com.sun.net.httpserver.HttpServer`（JDK 内置，无 Web 框架） |
| 数据库 | MySQL 8.0 / InnoDB / utf8mb4 |
| 数据访问 | JDBC + `PreparedStatement` 参数化查询，自增主键回填 |
| 前端 | 原生 HTML / CSS / JavaScript，单页实现 |
| 构建 | `javac` 直接编译，无 Maven / Gradle |
| 第三方依赖 | `mysql-connector-j 8.4.0`（已随仓库 `lib/` 提供） |

---

## 架构

按五层划分，上层只依赖下层：

```
view / web        ← 控制台界面 / HTTP 接口层
   ↓
controller        ← 用例编排、输入校验
   ↓
service           ← 业务规则（状态机、时段冲突、统计聚合）
   ↓
datastore         ← 数据访问层：六类实体的增删改查与统计，全部走 JDBC
   ↓
entity            ← 实体模型
```

两个入口共用同一套 `service` 层：`app.Main` 驱动控制台界面（`MainView`），
`com.pet.web.WebMain` 驱动 Web 服务。业务规则只写一份，界面可替换。

数据访问层对外只暴露静态方法，`service` 不感知 SQL 与连接；更换存储实现时改动收敛在
`DataStore` 一个类内。

---

## 数据库设计

六张表，由 `JdbcUtils` 在首次启动时自动创建（幂等，不会覆盖已有数据）：

| 表名 | 说明 | 关键索引 |
|---|---|---|
| `users` | 三类角色共用，`role` 区分 | `uk_username` 唯一、`idx_role` |
| `service_type` | 洗护分类 | — |
| `service_item` | 洗护项目，`on_sale` 控制上架 | `idx_type`、`idx_on_sale` |
| `technician` | 技师档案，与用户一对一 | `uk_user` 唯一 |
| `appoint_order` | 预约订单 | `idx_tech_date_slot` 复合、`idx_user`、`idx_status` |
| `service_log` | 服务流水，订单完成时写入 | `idx_order` |

几个实现要点：

- **时段冲突检测**走 `idx_tech_date_slot (tech_id, appoint_date, time_slot)` 复合索引，
  `SELECT ... LIMIT 1` 命中即返回，不做全表扫描
- **统计全部交给数据库计算**：订单计数用 `COUNT`，项目热度与技师单量用 `GROUP BY`，
  分类营收由 `service_log → appoint_order → service_item → service_type` 四表 JOIN 后
  分组求和，不在 Java 端遍历集合
- 所有 SQL 使用 `PreparedStatement` 参数化，杜绝拼接注入
- 主键由 `AUTO_INCREMENT` 生成，插入后通过 `getGeneratedKeys()` 回填到实体对象

完整建表语句见 [`sql/schema.sql`](sql/schema.sql)。

---

## 快速开始

需要 JDK 17 及以上，以及本机可用的 MySQL 8.0。

### 1. 配置数据库连接

复制配置文件并填入本机密码：

```bash
cp config/db.properties.example config/db.properties
```

编辑 `config/db.properties`：

```properties
db.url=jdbc:mysql://localhost:3306/pet_grooming?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
db.username=root
db.password=你的密码
```

该文件已被 `.gitignore` 排除，不会提交到仓库。
也可以用 `-Ddb.password=xxx` 启动参数覆盖，优先级高于配置文件。

### 2. 编译

Git Bash / Linux / macOS：

```bash
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java")
```

PowerShell：

```powershell
javac -encoding UTF-8 -cp "lib/*" -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

### 3. 运行 Web 版

Git Bash / Linux / macOS：

```bash
java -cp "out:lib/*" com.pet.web.WebMain
```

PowerShell / cmd：

```powershell
java -cp "out;lib/*" com.pet.web.WebMain
```

浏览器打开 <http://localhost:8888>

首次启动自动完成三件事：建库建表、写入演示数据（仅当用户表为空）、启动 HTTP 服务。
已存在的数据不会被覆盖，可反复启动。

### 4. 运行控制台版

```bash
java -cp "out:lib/*" app.Main      # Git Bash / macOS / Linux
java -cp "out;lib/*" app.Main      # PowerShell / cmd
```

### 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 宠主 | `user1` | `123456` |
| 技师 | `tech1` | `123456` |

### 关于课程练习

`src/recharge/`（会员充值系统）使用 SQLite，与主项目的 MySQL 无关。
如需运行，请自行下载 [`sqlite-jdbc`](https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.42.0.0/sqlite-jdbc-3.42.0.0.jar)
并放入 `lib/`。其余练习包无外部依赖。

---

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/login` | 登录 |
| POST | `/api/register` | 注册 |
| POST | `/api/changepassword` | 修改密码 |
| GET | `/api/profile` | 个人资料 |
| GET | `/api/types` | 洗护分类列表 |
| GET | `/api/items` | 洗护项目列表 |
| GET | `/api/technicians` | 技师列表 |
| GET/POST | `/api/orders` | 订单查询 / 下单 / 状态流转 |
| GET/POST | `/api/admin/users` | 用户管理 |
| GET/POST | `/api/admin/types` | 分类管理 |
| GET/POST | `/api/admin/items` | 项目管理 |
| GET/POST | `/api/admin/technicians` | 技师管理 |
| GET/POST | `/api/admin/orders` | 全量订单管理 |
| GET | `/api/admin/stats` | 经营统计 |

---

## 目录结构

```
config/
  db.properties.example     数据库连接模板（复制为 db.properties 后使用）
lib/
  mysql-connector-j-8.4.0.jar
sql/
  schema.sql                完整建表语句（供阅读或手动执行）
docs/
  admin-stats.png           管理员经营统计截图
  orders.png                订单管理截图
  booking.png               宠主预约页截图
src/
├── app/                    控制台入口 Main
├── com/pet/                主项目
│   ├── entity/             实体
│   ├── datastore/          JdbcUtils（连接与建表）+ DataStore（六类实体 CRUD 与统计）
│   ├── service/            业务层
│   ├── controller/         控制台侧用例编排
│   ├── view/               控制台界面
│   └── web/                HTTP 接口层 + 前端页面
├── datastructures/         二叉树、链表、栈、队列等实现与遍历
├── recharge/               会员充值管理系统（Swing 图形界面，SQLite）
├── voting/                 在线投票统计
├── notepad/                简易记事本
├── filemanager/            文件管理器
├── diary/                  文本日记读写
├── practice/               语法与集合练习
└── com/itheima/case0704/   考勤管理练习
```

---

## 已知限制

- 密码以明文存储，仅用于教学演示，未做哈希与加盐
- **未使用连接池**：每次数据操作新建连接，`try-with-resources` 关闭，高并发下会耗尽连接数
- 订单完成时「改状态 + 写流水」是两次独立调用，未纳入同一事务，极端情况下可能状态已改而流水缺失
- 会话状态保存在服务端内存，重启后需重新登录
- 列表接口全量返回，未做分页与条件筛选下推
- 后台仅做角色判断，未引入 RBAC 权限模型
- 前端为单文件内联实现，未做工程化拆分

这些是刻意保留的简化，便于把重心放在分层设计与业务规则上。
