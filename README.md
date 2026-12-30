# 校园跑腿任务发布与接单系统（Java EE 及高级开发课程设计）

> 学生：肖霄 ｜ 学号：24110741083 ｜ 班级：24软工2班
> 课程设计仓库：`javaee-cd-2026-24110741083-xiaoxiao`（由原选题仓库 `yujjxx/xiao` 迁移，保留全部提交历史）
> 题目：校园跑腿任务发布与接单系统（抽题编号以老师《选题确认单》登记为准）
> 基线：JavaEE 8 / Tomcat 9 / JSP / JDBC（严格按老师要求，不使用 Spring Boot 3 / Jakarta / Tomcat 10）

一个符合 JavaEE 8 课程基线的 Web 应用，实现校园跑腿任务的发布、接单、结算与评价闭环。

## 技术栈

| 项目 | 版本 / 说明 |
| --- | --- |
| 规范 | JavaEE 8（`javax.*`，Servlet 4.0） |
| 应用服务器 | Apache Tomcat 9.0.124 |
| JDK | 11 |
| 构建 | Maven 3，打包方式 `war` |
| 视图 | JSP + JSTL 1.2 + EL |
| 持久层 | JDBC + MySQL Connector/J 8.4.0 |
| 数据库 | MySQL 8，库名 `campus` |

## 仓库内容说明

- **我的项目（本人原创）**：仓库根目录的 `pom.xml`、`src/`、`sql/`、`DEPLOY.md`、本文档等，技术栈为 JavaEE 8 / Tomcat 9 / JSP / JDBC。
- **搭档的项目（非本人原创）**：`partner-game-config-admin/` 目录，来源 https://github.com/zyjsxh/game-config-admin ，Spring Boot 3 + Vue 3 前后端分离架构。仅用于配对部署验证，已按本机环境做端口与数据库密码适配；说明见 `partner-game-config-admin/README-搭档项目说明.md`。

### 数据库脚本与连接配置对照（统一说明）

本仓库包含两个独立项目的数据库脚本，**路径与连接配置互不混用**：

| 项目 | 数据库脚本（.sql） | 数据库连接配置 | 库名 |
| --- | --- | --- | --- |
| **本人课程设计项目（JavaEE 8 / Tomcat 9 / JSP / JDBC）** | `db/campus.sql`（课程设计必备脚本，与 `sql/campus.sql` 内容一致） | `src/main/resources/db.properties`（`url` 指向 `campus`；密码不入库，由环境变量 `DB_PASSWORD` 或 IDEA VM options `-Ddb.password=...` 提供） | `campus` |
| **搭档项目（Spring Boot 3 + Vue 3，仅配对部署验证，非本人原创）** | `partner-game-config-admin/backend/src/main/resources/db/schema.sql`、`data.sql`（另有 `upgrade-v2.sql`、`upgrade-v3.sql`） | `partner-game-config-admin/backend/src/main/resources/application.yml` | `game_config` |

结论：本人项目的建库与运行**只需要 `db/campus.sql`**；`partner-game-config-admin/backend/src/main/resources/db/` 下的 `schema.sql` 与 `data.sql` 是搭档游戏配置后台自己的建表/初始化脚本，用于我本机部署搭档项目做配对验证，**不是本人项目的数据库连接配置，本人代码也不引用它们**。完整导入命令见 [docs/架构与数据库文档.md 第 4 节](docs/架构与数据库文档.md#42-完整-mysql-导入命令示例)。

## 功能

- 用户注册、登录、个人中心（Session 会话）
- 任务发布、任务大厅筛选、任务详情、接单
- 任务状态流转：`PENDING → ACCEPTED → COMPLETED → (订单 PAID) → 已评价`；`PENDING → CANCELLED`（与 `db/campus.sql`、`docs/需求/需求规格说明书.md` 一致）
- 订单结算、评价提交与查看
- 联系我们页面、FAQ

## 课程设计必备文件索引

| 必备项 | 路径 |
| --- | --- |
| README | `README.md`（本文档） |
| 数据库脚本（.sql） | `db/campus.sql`（同 `sql/campus.sql`） |
| AI_LOG | `AI_LOG.md`（AI 协作逐条留痕） |
| 需求文档 | `docs/需求文档.md`、`docs/需求/需求规格说明书.md` |
| 架构与数据库文档 | `docs/架构与数据库文档.md`、`docs/设计/架构设计说明书.md`、`docs/设计/数据库设计说明书.md`、`docs/设计/接口清单.md` |
| 测试文档 | `docs/测试/测试用例与测试报告.md` |

## 目录结构

```
pom.xml                       Maven WAR 构建配置
db/campus.sql                 建库建表与演示数据（课程设计必备数据库脚本）
sql/campus.sql                同上，保留原选题仓库路径
docs/需求文档.md               需求文档索引
docs/需求/需求规格说明书.md     系统边界、角色、用例、功能/非功能需求与验收标准
docs/架构与数据库文档.md        架构与数据库文档总览
docs/设计/架构设计说明书.md     分层图、部署图、ADR、非功能与安全自查
docs/设计/数据库设计说明书.md   E-R、表结构、约束、索引与一致性
docs/设计/接口清单.md           Servlet 路由、参数与返回契约
docs/测试/测试用例与测试报告.md 用例、缺陷与回归记录
AI_LOG.md                     AI 协作记录（时间/工具/目的/提示要点/采纳与修改）
DEPLOY.md                     配对部署验证与运行说明
src/main/java/com/campus/
    bean/                     实体类
    dao/                      JDBC 数据访问层
    service/                  业务逻辑层（接单/支付事务、评分汇总）
    servlet/                  Controller 层（用户、任务、订单、评价、联系）
    util/                     DBManager、EncodingFilter
src/main/resources/db.properties  数据库地址与账号（密码不入库）
src/main/webapp/
    index.jsp                 首页
    contact.jsp               联系我们
    jsp/                      登录、任务大厅、发布、详情、我的订单等页面
    WEB-INF/header.jspf       公共导航
    WEB-INF/web.xml           Servlet 4.0 部署描述文件
    css/style.css             风格样式
实验报告/ 截图/ 代码包/         八个实验报告、运行截图与提交代码包
docs/verification/            双向部署验证截图
partner-game-config-admin/    搭档项目（非本人原创，见下方说明）
```

## 本地运行

1. **导入 IDEA**：以 Maven 项目方式打开本仓库，设置 JDK 11。
2. **初始化数据库**（脚本自带 `CREATE DATABASE` 与 `USE campus`，无需先手工建库）：
   ```bash
   mysql -u root -p --default-character-set=utf8mb4 < db/campus.sql
   # Windows 绝对路径示例：
   mysql -u root -p --default-character-set=utf8mb4 < "D:\WorkSpace\javaee-cd-2026-24110741083-xiaoxiao\db\campus.sql"
   # 导入核验：
   mysql -u root -p -e "USE campus; SHOW TABLES; SELECT COUNT(*) FROM user;"
   ```
   交互式 `SOURCE` 导入方式、常见问题与两个项目脚本的关系见 [数据库脚本与连接配置对照](#数据库脚本与连接配置对照统一说明) 与 [docs/架构与数据库文档.md](docs/架构与数据库文档.md#4-建库与运行)。
3. **配置数据库密码**：`db.properties` 中密码留空，运行时设置环境变量 `DB_PASSWORD`，或在 IDEA 的 VM options 中加 `-Ddb.password=你的本机密码`（不要把密码写进仓库）。
4. **配置 Tomcat 9**：添加 `Tomcat Local`，部署工件 `campus:war exploded`，Application context 填 `/campus`。
5. **启动并访问**：`http://localhost:8080/campus/`

演示账号：`zhangsan` / `lisi` / `wangwu` / `zhaoliu` / `sunqi` / `zhouba`，密码均为 `123456`（`admin` 同为 `123456`）。
- 验收主路径：`zhangsan` 发布 → `lisi` 接单/完成 → `zhangsan` 支付 → 评价。
- 演示数据分布：7 个用户、10 条任务（`PENDING` 4 条、`ACCEPTED` 3 条、`COMPLETED` 3 条）、6 条结算订单、2 条评价，可在任务大厅按三种状态筛选演示完整流程。

## AI 工具使用声明

按《Java EE及高级开发课程设计-设计方案》第七部分 AI 使用分级规范如实声明：
- 使用 **WorkBuddy（AI 编程助手）** 辅助环境排错、JavaEE 8 工程骨架、报错解释、页面样式草案、文档骨架与措辞整理（L1/L2）。
- 所有实质性协作（架构方案比选、需求拆解、数据库与接口设计草案、核心业务规则、重构方案）均已在 [`AI_LOG.md`](AI_LOG.md) 逐条记录时间、工具、目的、提示要点、产出摘要及采纳/修改情况，并说明未采纳的 AI 建议及原因。
- 核心代码由本人逐项核对、实机运行与回归测试，可在视频答辩中说明调用链与设计取舍；未使用 AI 伪造运行结果、测试数据或提交时序，未整包提交 AI 代做项目。

## 配对部署验证

| 方向 | 状态 | 关键证据 |
| --- | --- | --- |
| 我部署搭档项目 | 成功（本机完整跑通） | `https://github.com/zyjsxh/game-config-admin`；后端 8081 + 前端 5173；`admin / admin123` 登录成功；本仓库 Issues #2 |
| 搭档部署我的项目 | 成功（搭档已独立完成部署） | 本仓库 Issues #1（张雨佳部署 campus 结果记录）；`DEPLOY.md` + `docs/verification/16-部署验证Issue-搭档部署我的项目.png` |

- 搭档项目本机访问：`http://localhost:5173/`；局域网访问：`http://192.168.56.1:5173/`（Vite 以 `--host 0.0.0.0` 启动，未申请公网域名）。
- 本机环境：JDK 21（`D:\JDK-21`）、Maven 3.9.14、Node 22.22.2、MySQL 8。
- 实际卡点：8080 被本人 Tomcat 占用 → 后端改 8081 并同步 Vite 代理；MySQL 默认密码不一致 → 改 `application.yml`；Java `JAVA_HOME` 失效 → 临时指定 JDK 21；Windows 防火墙 → 放行 Node.js。
- 验证记录、命令与截图见 [DEPLOY.md 第六节](DEPLOY.md#六配对部署验证)，截图文件位于 `docs/verification/`。

