# 线上宠物洗护预约服务系统

一个面向宠物洗护门店的预约管理系统，覆盖宠主下单、技师接单、管理员经营分析三类角色。
使用 **Java 17 标准库** 从零实现，**不依赖任何第三方库**——REST 接口层基于 JDK 内置的
`com.sun.net.httpserver.HttpServer` 手写路由分发、参数校验与角色鉴权，前端为原生 HTML/CSS/JS
单文件页面，无 CDN 引用。

课程设计作品，独立完成全部设计、编码与联调。

![界面预览](docs/screenshot.png)

---

## 功能概览

**宠主端**
- 注册 / 登录、查看个人资料、修改密码
- 浏览服务类型与服务项目、按项目筛选可预约技师
- 选择时段下单、查看订单状态、取消未开始的订单

**技师端**
- 查看分配给自己的订单，接单 / 开始服务 / 完成服务

**管理员端**
- 用户、服务类型、服务项目、技师四类基础数据维护
- 全量订单查询与状态干预
- 经营统计：系统总览、项目热度、技师月度接单量、分类营收

### 订单状态机

```
待接单 ──接单──> 服务中 ──完成──> 已完成 ──> 生成服务流水
   │                │
   └──取消──────────┴──> 已取消
```

下单时校验同技师时段冲突，超时未接单自动取消；订单完成即写入服务流水，供统计模块聚合。

---

## 技术栈

| 层面 | 选型 |
|---|---|
| 语言 | Java 17 |
| HTTP 服务 | `com.sun.net.httpserver.HttpServer`（JDK 内置） |
| 数据存储 | 进程内数据结构（`LinkedHashMap` + 自增主键），未接入数据库 |
| 前端 | 原生 HTML / CSS / JavaScript，单页 1189 行 |
| 数据格式 | 手写 JSON 序列化 / 解析，UTF-8 编解码 |
| 第三方依赖 | **无** |

数据层位于 `com.pet.datastore.DataStore`，以静态门面统一暴露六类实体的增删改查，
上层的 `service` 只依赖这一组方法，不直接操作集合——换成 JDBC 或任意 ORM 时，
改动收敛在 `DataStore` 一个文件内。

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
datastore         ← 数据访问门面，六类实体的增删改查收敛至单一入口
   ↓
entity            ← 实体模型
```

两个入口共用同一套 `service` 层：`app.Main` 驱动控制台界面（`MainView`），
`com.pet.web.WebMain` 驱动 Web 服务。业务规则只写一份，界面可替换。

---

## 快速开始

只需要 JDK 17 及以上，**不需要下载任何 jar**。

### 1. 编译

Git Bash / Linux / macOS：

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
```

PowerShell：

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

### 2. 运行 Web 版

```bash
java -cp out com.pet.web.WebMain
```

浏览器打开 <http://localhost:8888>

服务启动时会打印种子数据初始化结果，并按角色列出演示账号。

### 3. 运行控制台版

```bash
java -cp out app.Main
```

### 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 宠主 | `user1` | `user18888` |
| 技师 | `tech1` | `123456` |

### 关于课程练习

`src/com/pet/`（主项目）零依赖，`javac` 直接编译即可。

`src/recharge/`（会员充值系统）使用 SQLite 作为存储，需要额外下载驱动
`org.xerial:sqlite-jdbc:3.42.0.0`（[Maven Central](https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.42.0.0/sqlite-jdbc-3.42.0.0.jar)），
放入 `lib/` 后运行：

```bash
java -cp "out:lib/*" recharge.RechargeMain      # Git Bash / macOS / Linux
java -cp "out;lib/*" recharge.RechargeMain      # PowerShell / cmd
```

为保持仓库轻量，该 jar（13 MB）未纳入版本控制。

---

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/login` | 登录 |
| POST | `/api/register` | 注册 |
| POST | `/api/changepassword` | 修改密码 |
| GET | `/api/profile` | 个人资料 |
| GET | `/api/types` | 服务类型列表 |
| GET | `/api/items` | 服务项目列表 |
| GET | `/api/technicians` | 技师列表 |
| GET/POST | `/api/orders` | 订单查询 / 下单 / 状态流转 |
| GET/POST | `/api/admin/users` | 用户管理 |
| GET/POST | `/api/admin/types` | 服务类型管理 |
| GET/POST | `/api/admin/items` | 服务项目管理 |
| GET/POST | `/api/admin/technicians` | 技师管理 |
| GET/POST | `/api/admin/orders` | 全量订单管理 |
| GET | `/api/admin/stats` | 经营统计 |

---

## 目录结构

`src/com/pet/` 为本项目主体，其余目录是同期课程练习，保留以记录学习轨迹。

```
src/
├── app/                   控制台入口 Main
├── com/pet/               主项目
│   ├── entity/            实体
│   ├── datastore/         数据访问门面（六类实体 + 自增主键）
│   ├── service/           业务层
│   ├── controller/        控制台侧用例编排
│   ├── view/              控制台界面
│   └── web/               HTTP 接口层 + 前端页面
├── datastructures/        二叉树、链表、栈、队列等实现与遍历
├── recharge/              会员充值管理系统（Swing 图形界面）
├── voting/                在线投票统计
├── notepad/               简易记事本
├── filemanager/           文件管理器
├── diary/                 文本日记读写
├── practice/              语法与集合练习
└── com/itheima/case0704/  考勤管理练习
```

---

## 已知限制

- **数据仅存于内存**，进程退出即重置；每次启动按种子数据重建，未做持久化
- 密码以明文存储，仅用于教学演示，未做哈希与加盐
- 会话状态保存在服务端内存，重启后需重新登录
- 未实现分库分表、缓存、连接池、并发压测等生产级能力
- 前端为单文件内联实现，未做工程化拆分
- 后台接口仅做角色判断，未引入完整权限模型

这些是刻意保留的简化，便于把重心放在分层设计与业务规则上。
