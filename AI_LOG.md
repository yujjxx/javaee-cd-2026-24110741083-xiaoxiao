# AI_LOG — AI 协作留痕

> 课程：Java EE 及高级开发课程设计（任课教师：骆霄）
> 学生：肖霄（学号 24110741083，24软工2班）
> 题目：校园跑腿任务发布与接单系统
> 仓库：`javaee-cd-2026-24110741083-xiaoxiao`（由原选题仓库 `yujjxx/xiao` 迁移）
> 说明：按《设计方案》表9 L2 级要求逐条记录实质性 AI 协作；L1 级（语法查询、报错解释、措辞润色）仅在 README 声明，不逐条登记。本人对全部提交内容负责，能说明关键代码调用链与设计取舍。

---

## 第 1 条 · 技术基线纠偏与 Maven WAR 骨架

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-11-08 至 2026-12-02 |
| 工具 | WorkBuddy（AI 编程助手，Claude 模型） |
| 目的 | 按老师 JavaEE 8 基线重建工程，替代初版不符合要求的 Spring Boot 3 / Jakarta 实现 |
| 提示要点 | “严格使用 Tomcat 9 / JavaEE 8 / javax.servlet，不使用 Spring Boot 3 或 Jakarta，给出 Maven WAR 配置与分层包结构” |
| 产出摘要 | `pom.xml`（`javax.servlet-api 4.0.1 provided`、JSTL 1.2、MySQL Connector/J 8.4.0、JDK 11、war 打包）、`src/main/java/com/campus/{bean,dao,service,servlet,util}` 分层骨架、`WEB-INF/web.xml` Servlet 4.0 |
| 采纳与修改 | 采纳分层骨架与依赖版本；本人将旧 Spring Boot 3 代码备份到 `backup/springboot-old` 后弃用，手工核对 `javax.*` 导入与 `pom.xml` 打包方式。对应提交 `949efea`、`ca88861` 等 |
| 未采纳及原因 | 未采纳 AI 建议的 Spring Boot 3 + Thymeleaf 方案：老师明确要求 Tomcat/JavaEE 8 基线，Spring Boot 3 依赖 Jakarta EE 与 Tomcat 10，无法在 Tomcat 9 部署 |

## 第 2 条 · 数据库脚本与密码外置

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-02 |
| 工具 | WorkBuddy |
| 目的 | 建立 `user / task / order_info / review` 四张表与演示数据，并避免数据库密码入库 |
| 提示要点 | “设计校园跑腿的建库脚本，包含用户、任务、结算、评价四表，密码不要写死在源码里” |
| 产出摘要 | `sql/campus.sql`（现同步至 `db/campus.sql`）；`db.properties` 中 `password=` 留空，`DBManager` 读取 `DB_PASSWORD` 环境变量或 `-Ddb.password` JVM 参数 |
| 采纳与修改 | 采纳四表结构与唯一键 `uk_username`、`uk_task`；本人补充 `idx_publisher / idx_taker / idx_status / idx_reviewee` 索引，并核对 `DECIMAL(10,2)` 金额精度与 `utf8mb4` 字符集。对应提交 `e11656b`、`de405ae` |
| 未采纳及原因 | 未采纳把 root 密码写入 `db.properties` 的简化做法：违反 `.gitignore` 不泄漏密钥的仓库规范 |

## 第 3 条 · 分层业务实现与事务边界

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-02 |
| 工具 | WorkBuddy |
| 目的 | 实现登录注册、任务发布/接单/完成/取消、订单支付、评价提交的 DAO/Service/Servlet |
| 提示要点 | “按 Controller–Service–DAO 三层实现，接单与支付要放在同一个 JDBC 事务里，防止并发重复接单和余额不一致” |
| 产出摘要 | `UserService`、`TaskService`（`accept()` 开启事务校验 `PENDING` 与禁止自接单，更新状态并插入 `UNPAID` 订单）、`OrderService`（`pay()` 事务内扣款、加款、置 `PAID`）、`ReviewService`（去重并更新平均评分）、5 个 `@WebServlet` |
| 采纳与修改 | 采纳事务边界与状态机；本人核查 `accept()` 中 `updateStatus` 条件更新返回值、`ORDER` 表 `uk_task` 唯一约束，以及失败时 `rollback()` 与 `setAutoCommit(true)` 恢复。对应提交 `4644431`、`dd17bf7`、`e5c9e11`、`1a75dae`、`d41a8ff`、`c46dd95`、`4a5ec31` |
| 未采纳及原因 | 未采纳“用 `SELECT` 后再 `UPDATE` 不做事务”的简化版本：并发下会出现同一任务被两人接单 |

## 第 4 条 · 中文乱码与静态资源 MIME 修复

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-02 |
| 工具 | WorkBuddy |
| 目的 | 解决 JSP 中文乱码与 `css/style.css` 被浏览器当 HTML 解析导致样式不加载 |
| 提示要点 | “Tomcat 9 + JSP 中文乱码，CSS 请求 Content-Type 不对，如何统一 UTF-8 与静态资源 MIME？” |
| 产出摘要 | `web.xml` 增加 `<jsp-property-group><page-encoding>UTF-8</page-encoding></jsp-property-group>`；`EncodingFilter` 对动态请求设 UTF-8，对 `.css/.js/.png/.jpg` 显式设置正确 MIME |
| 采纳与修改 | 采纳并实测在 Edge/IDEA 中刷新生效；本人补充 `Ctrl+Shift+R` 强刷验证，排除浏览器旧缓存干扰。对应提交 `afc6aae` |
| 未采纳及原因 | 未采纳在每个 JSP 顶部逐个写 `pageEncoding` 的方案：维护分散、易遗漏，`web.xml` 统一配置更可靠 |

## 第 5 条 · 页面设计与卡片样式

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-02 |
| 工具 | WorkBuddy |
| 目的 | 依据四张设计图改造首页、任务大厅、发布页、联系我们页，并补充详情页样式 |
| 提示要点 | “按设计图给出青绿色主题、响应式布局与任务卡片样式，统一页脚” |
| 产出摘要 | `index.jsp`、`contact.jsp`、`jsp/*.jsp`、`css/style.css`（`.detail-card`、`.detail-meta`、`.reward-lg`、`.detail-info`、`.detail-desc`、`.detail-actions`、`.order-info` 等） |
| 采纳与修改 | 采纳视觉方案；本人按老师要求把全部页脚改为 `© 2026 昆明学院跑腿平台`，并对照浏览器实际渲染微调卡片间距。对应提交 `a6ffa65`、`284ccf9`、`5c9f56f`、`a65819f`、`e5b94df` |
| 未采纳及原因 | 未采纳引入前端构建工具（Vite/Tailwind）的建议：本门课程基线是 JSP + CSS，避免增加与 JavaEE 8 无关的构建链 |

## 第 6 条 · 任务详情 500 错误定位与修复

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-03 |
| 工具 | WorkBuddy |
| 目的 | 修复 `http://localhost:8080/campus/task?action=detail&id=1` 返回 500 与详情无样式 |
| 提示要点 | “任务详情页报错 500，检查 EL 表达式与 JSTL 函数库” |
| 产出摘要 | 定位到 `task-detail.jsp` 误用不存在的 `${task.publishTime}`；引入 `<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>` 并改为 `${fn:replace(task.createTime, 'T', ' ')}`；同步 IDEA 源码、Tomcat `out/artifacts`、Maven `target` 与仓库副本 |
| 采纳与修改 | 采纳修复；本人在 IDEA/Tomcat 9 实机重启验证详情页可正常打开且卡片样式加载。对应提交 `e5b94df` |
| 未采纳及原因 | 未采纳“新增 `publishTime` 字段改数据库表”的建议：会影响已入库脚本与实体一致性，格式化 `createTime` 成本更低 |

## 第 7 条 · 双向部署验证与实验材料整理

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-02 至 2026-12-03 |
| 工具 | WorkBuddy |
| 目的 | 本机部署搭档项目 `zyjsxh/game-config-admin`、协助搭档部署本人项目，并在仓库 Issues 与实验报告中留痕 |
| 提示要点 | “给出搭档 Spring Boot 3 + Vue3 项目在本机的部署步骤，处理 8080 端口冲突、JDK21、MySQL 密码、Vite 代理与防火墙，并写部署验证 Issue” |
| 产出摘要 | `partner-game-config-admin/` 本机适配版与 `README-本机运行.md`、`run-partner-project.bat`；`DEPLOY.md` 第六节；Issues #1/#2；`docs/verification/11~16` 截图；8 份实验报告 |
| 采纳与修改 | 采纳部署步骤；本人确认搭档项目仅作配对验证，在 README 中明确标注“搭档的项目（非本人原创）”；Issue 中把蓝色链接改为 `<https://...>` 避免全角标点混入 URL。对应提交 `1967f8a`、`92332fe`、`2de2bbe` |
| 未采纳及原因 | 未采纳把搭档项目合并进本人 `src/` 的建议：会混淆原创边界，不符合独立完成与 AI/来源如实声明要求 |

## 第 8 条 · 课程设计合规整改与仓库迁移

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-28 |
| 工具 | WorkBuddy |
| 目的 | 根据平台检查结果表整改“仓库名 `xiao` 不合规、缺 AI_LOG 与需求文档”，迁移到 `javaee-cd-2026-24110741083-xiaoxiao` 并补齐必备文件 |
| 提示要点 | “按 `javaee-cd-年份-学号-姓名拼音` 建仓库，迁移原选题仓库全部提交，补齐 README、数据库脚本、AI_LOG、需求文档、架构与数据库文档，并在平台配置令牌与版本更新提醒” |
| 产出摘要 | 新仓库保留原 29 次提交历史；新增 `AI_LOG.md`、`docs/需求/需求规格说明书.md`、`docs/设计/架构设计说明书.md`、`docs/设计/数据库设计说明书.md`、`docs/设计/接口清单.md`、`docs/架构与数据库文档.md`、`docs/测试/测试用例与测试报告.md`、`db/campus.sql`，并更新 README |
| 采纳与修改 | 采纳整改方案；本人核对学号 24110741083、姓名拼音 xiaoxiao 与平台页面要求，确认密码与令牌由本人掌握 |
| 未采纳及原因 | 未采纳“直接把 `xiao` 改名覆盖”的做法：保留原选题仓库作为历史备份，便于答辩时对照提交记录 |

## 第 9 条 · 按第 1 轮评语补齐用例图、验收主路径与建库命令

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-29 |
| 工具 | WorkBuddy |
| 目的 | 依据平台《第 1 版 · 实现起步 · afc6b73》评语，修正用例模型展示、验收主路径章节、建库命令与数据库脚本说明，并提升提交信息规范性 |
| 提示要点 | “按评语在需求规格说明书补标准 Mermaid 用例图与 UC1–UC5 全部用例、补验收测试主路径，完善 mysql 导入命令，统一说明 db/campus.sql 与搭档项目 schema.sql/data.sql 的关系，采用『类型: 描述』规范提交” |
| 产出摘要 | `docs/需求/需求规格说明书.md` 改用标准 `usecaseDiagram` 语法展示 UC1–UC10 并补用例一览表、UC1/UC2/UC3/UC7/UC10 描述、第 7 节验收判定表；`docs/需求文档.md` 锚点对齐；`docs/架构与数据库文档.md` 与 `docs/设计/数据库设计说明书.md` 补完整命令行与交互式 `SOURCE` 导入示例；`README.md` 增「数据库脚本与连接配置对照」并修正状态机表述 |
| 采纳与修改 | 采纳文档补齐与规范提交格式；本人核对 `partner-game-config-admin/backend/src/main/resources/db/schema.sql` 建的是 `game_config` 库、`db/campus.sql` 建 `campus` 库，确认二者属不同项目后，在 README 与架构文档显式对照澄清，避免平台自动扫描再次误判；本轮按 `docs: ...` 格式拆分语义清晰的提交 |
| 未采纳及原因 | 未采纳“把搭档项目 schema.sql/data.sql 当成主项目脚本合并或改写代码连接配置”的建议：搭档项目仅用于配对部署验证，合并会混淆原创边界并破坏 JavaEE 8 基线；未改写历史提交（避免强推覆盖既有提交时序），改用新增规范提交提升提交信息规范性 |

## 第 10 条 · 第 2 版评语整改：同连接事务修复、演示数据与部署文档

| 字段 | 内容 |
| --- | --- |
| 时间 | 2026-12-30 |
| 工具 | WorkBuddy |
| 目的 | 按第 2 版评语加强 Service 层事务原子性、完善 DEPLOY.md 数据库密码与 Tomcat 部署步骤、补充多状态演示数据与支付事务异常测试、打里程碑 tag |
| 提示要点 | “检查 TaskService/OrderService 事务是否覆盖同一连接上的接单与支付 SQL，补充余额不足与并发支付用例，完善 DEPLOY.md，增加各状态任务样例，为核心功能打 tag” |
| 产出摘要 | `TaskDao`/`OrderDao`/`UserDao`/`ReviewDao` 新增接收外部 `Connection` 的重载方法；`TaskService.accept/cancel`、`OrderService.pay`、`ReviewService.submit` 改为同连接事务，`pay()` 用 `SELECT ... FOR UPDATE` 锁订单行，接单/支付条件更新防并发；修复 `OrderDao.findBy` 未绑定参数的缺陷；`db/campus.sql` 与 `sql/campus.sql` 同步扩充至 7 用户/10 任务（PENDING 4、ACCEPTED 3、COMPLETED 3）/6 订单/2 评价；`DEPLOY.md` 补全密码配置三种方式与 IDEA/命令行 Tomcat 部署步骤；测试报告新增 TC-18~TC-24 与 BUG-06 |
| 采纳与修改 | 采纳事务重构建议；本人核对后发现原代码虽写 `setAutoCommit(false)`，但 DAO 各自 `DBManager.getConnection()` 导致事务未覆盖实际 SQL，属实质缺陷，故先做同连接 DAO 重载再编译打包（`mvn -o -DskipTests package` 通过），并在本机 MySQL 8 上执行真实回归：接单原子性、重复接单、越权支付、余额不足、并发支付（1 成功 1 失败，余额仅扣一次）全部通过，验证后重新导入脚本恢复干净数据；为新用户与多状态订单手工核对余额等式与评分均值；按 `fix:`/`docs:`/`feat:` 格式拆分提交并为里程碑打 tag |
| 未采纳及原因 | 评语中 `partner-game-config-admin/backend/src/main/java/com/campus/service/TaskService.java` 路径不存在（搭档项目实际包名为 `com.gameconfig`），属于平台自动拼接路径错误；实际修复对象为本人项目 `src/main/java/com/campus/service/TaskService.java` 与 `OrderService.java`。未采纳引入 Spring `@Transactional` 的建议：课程基线为原生 JavaEE 8 / JDBC，手工事务更贴合教学要求 |

---

## 合规声明

- 本人使用 AI 主要用于环境排错、设计草案、样板代码、文档骨架与措辞整理；核心业务规则、设计取舍与最终代码由本人逐项核对并在答辩中说明。
- 未使用 AI 伪造运行结果、测试数据或提交时序；截图均来自本机真实运行与平台/仓库页面。
- 本日志条目与仓库提交时间、提交内容对应，可在答辩时按提交号追溯。
