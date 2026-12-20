# CloudMall 阶段四禅道工作空间初始化与真实缺陷闭环台账

> **对应环境**：禅道项目管理平台（`http://localhost:8090`，容器 `cloudmall-zentao`，镜像 `easysoft/zentao:latest`，编排见 [docker-compose-infra.yml](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/deploy/docker-compose-infra.yml)）  
> **适用考核**：《微服务架构系统开发综合实训》非试卷考核 60% 报告过程佐证（缺陷管理、用例执行、迭代进度与 Git 协同闭环）  
> **核实说明**：本文档中所有 Git 提交哈希、文件路径与代码细节均核实自仓库真实历史（`git log` 与源码快照）；环境/配置类问题如实标明“环境配置修复/无代码变更”。因当前处于待禅道容器启动补录阶段，10 条缺陷在代码与本地环境中均已完成修复验证，禅道侧状态统一标注为 **已关闭 / 待禅道补录**。

---

## 一、禅道（`http://localhost:8090`）工作空间初始化清单

### 1.1 基础服务与产品信息

启动基础设施编排后访问 `http://localhost:8090` 完成首次安装向导（容器已启用 `MYSQL_INTERNAL: "true"` 与持久化卷 `zentao_data`，与业务 MySQL `3307` 彼此隔离）：

| 配置项 | 推荐值 / 说明 |
| :--- | :--- |
| **访问地址** | `http://localhost:8090`（宿主机 `8090` → 容器 `80`） |
| **产品名称** | `CloudMall 云购微服务电商平台` |
| **产品代号** | `cloudmall` |
| **产品类型** | 正常（单产品多迭代模式，对应前后端 + 网关 + 4 业务微服务） |
| **模块划分** | `cloudmall-common`（公共底座）、`cloudmall-gateway`（网关与聚合文档）、`cloudmall-user`（用户与工单）、`cloudmall-product`（商品与库存）、`cloudmall-order`（购物车与订单）、`cloudmall-operation`（优惠券与统计）、`cloudmall-web`（Vue 3 前端）、`deploy-infra`（Docker 与初始化脚本） |
| **默认分支/代码库** | Git 仓库 `dev`（主集成分支），各成员从 `dev` 切出特性分支合并 |

> **初始化核对项**
> - [ ] 已通过 `docker compose -f deploy/docker-compose-infra.yml up -d cloudmall-zentao` 启动禅道并确认 `http://localhost:8090` 可打开
> - [ ] 已修改管理员初始密码，并创建项目/执行空间 `CloudMall 微服务电商平台实训`
> - [ ] 已建立上述 8 个模块分类，与 Maven 多模块及前端/部署目录一一对应

### 1.2 成员 A / 成员 B 账号与角色配置

| 成员代号 | 禅道账号（建议） | 禅道角色权限 | 主责模块与工作范围 |
| :--- | :--- | :--- | :--- |
| **成员 A** | `memberA`（初始化时绑定真实姓名） | 管理员 / 产品经理 / 研发 / 测试负责人 | `cloudmall-common`、`cloudmall-gateway`、`cloudmall-user`、`cloudmall-product`、`cloudmall-web`（外壳与商品/用户/后台页）、`deploy-infra`、分支合并守门 |
| **成员 B** | `memberB`（初始化时绑定真实姓名） | 研发 / 测试 | `cloudmall-order`、`cloudmall-operation`、`cloudmall-web`（购物车/结算/订单/优惠券/看板页）、接口与性能联调协同 |

> 提示：可在“组织 → 权限”中保留管理员对产品的配置权限，同时授予成员 A 与成员 B 创建/指派/解决/关闭 Bug、维护测试用例及提单权限，以便实现“A 提单 → B 修复 → A 回归关闭”或“自测发现 → 记录根因 → 回归关闭”的双向闭环留痕。

### 1.3 迭代（Sprint）划分

按实训阶段划分 4 个连续迭代，并与仓库真实提交里程碑对齐：

| 迭代编号 | 迭代名称 | 对应日期/窗口 | 核心交付范围 | 对应仓库里程碑提交（已核实） |
| :--- | :--- | :--- | :--- | :--- |
| **Sprint 1** | 阶段一：公共底座与基础设施 | 2026-12-14 上午 | 父工程 POM、`cloudmall-common`、`cloudmall-gateway` 骨架、4 服务骨架、`docker-compose-infra.yml`、初始化 SQL | `2ed1d84` |
| **Sprint 2** | 阶段二：核心业务微服务开发 | 2026-12-14 下午 | 成员 A `user` / `product` 服务与单测、Knife4j 网关文档修复；成员 B `order` / `operation` 服务、Quartz 任务与单测 | `3be8fbe`、`27ef2bb`、`be83c37`、`9123741`、`b80eb43`、`cdb96de`、`6025d1f` |
| **Sprint 3** | 阶段三：前端页面重构与合并联调 | 2026-12-14 晚 ~ 2026-12-20 | 前端液态玻璃 UI 重构、SQL 中文编码修复、并行分支合并与 3 处冲突解决、全链路入口与购物车角标打通 | `9f2bda8`、`3136556`、`f7bc6b4`、`472252f`、`baf5da7`、`259a298`、`b47b68a` |
| **Sprint 4** | 阶段四：压测验证、容器部署与报告归档 | 2026-12-20 起 | 双实例负载均衡与 API 回归脚本、JMeter 压测脚本、应用层 Docker 编排、禅道缺陷闭环台账与实训报告定稿 | 本阶段文档与脚本交付 |

### 1.4 需求-任务-测试用例-缺陷关联规范

为保证过程文档可追溯，所有禅道对象均遵循 **“需求 → 任务 → 测试用例 → 缺陷 → Git 提交”** 的双向链路：

1. **需求（Story）**：按业务域拆解（例如“用户认证与地址簿”“商品目录与防超卖扣库存”“网关 JWT 鉴权与文档聚合”“下单结算与超时关单”“前端液态玻璃统一外壳”），每条需求挂载所属模块与迭代。
2. **任务（Task）**：每条需求下拆分开发任务、联调任务与测试任务，指派至具体成员并记录预估/消耗工时，用于驱动燃尽图。
3. **测试用例（Case）**：与需求 1:N 关联，分为单元测试、接口安全测试、前端交互测试与并发压测用例；执行失败时在禅道结果页直接点击 **“转 Bug”** 自动携带复现步骤与关联用例 ID。
4. **缺陷（Bug）**：严格执行 4 态闭环流转：
   - `激活（Active）`：录入复现步骤、环境信息、严重等级（1 致命 / 2 严重 / 3 一般 / 4 轻微）与影响迭代；
   - `已解决（Resolved）`：研发填写解决方案（已解决 / 外部原因 / 设计如此等）、根因分析、关联 Git 提交哈希；
   - `已关闭（Closed）`：验证通过后由提单人或测试负责人回归关闭，并附回归结果说明；若回归失败则点击“激活”重开。
5. **推荐分支与提交关联写法（`[Bug#N]`）**：
   - 分支命名规范：`feat/memberA-<module>`、`feat/memberB-<module>`、`fix/<short-topic>`（缺陷热修分支）；
   - 后续新增修复提交统一推荐采用以下 Conventional Commits 关联写法：
     ```text
     fix(gateway): [Bug#3] 修复Knife4j网关聚合文档路由与白名单配置
     fix(sql): [Bug#5] 为初始化脚本补充SET NAMES utf8mb4修复中文乱码
     merge(web): [Bug#10] 合并origin/dev并解决3处前端路由与布局冲突
     ```
   - 补录历史缺陷时：因既有历史提交产生于禅道补录前、提交消息内未包含 `[Bug#N]`，请在禅道 Bug 详情的 **“备注 / 相关版本”** 字段如实填写下方台账核实的真实 Git 短哈希（如 `27ef2bb`、`f7bc6b4`、`472252f`、`259a298`），严禁篡改既有提交历史。

---

## 二、10 条真实缺陷闭环台账（`[Bug#1]` ~ `[Bug#10]`）

### 2.1 缺陷闭环总览速查表

| 缺陷编号 | 缺陷标题 | 严重等级 | 所属模块 | 发现阶段 | 关联提交哈希（已核实） | 验证状态 |
| :--- | :--- | :---: | :--- | :--- | :--- | :--- |
| `[Bug#1]` | IDEA 构建报错 `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN` | 1-致命 | `deploy-infra` / 构建环境 | Sprint 1 底座构建 | 环境配置修复/无代码变更 | 已关闭 / 待禅道补录 |
| `[Bug#2]` | `CommonUtilsTest` 种子账号 BCrypt 密码校验失败 | 2-严重 | `cloudmall-common` | Sprint 1 单元测试 | `2ed1d84`（初始化合入前修复，随底座提交入库） | 已关闭 / 待禅道补录 |
| `[Bug#3]` | Knife4j 网关 `http://localhost:8080/doc.html` 报“文档请求异常” | 2-严重 | `cloudmall-gateway` | Sprint 2 接口联调 | `27ef2bb` | 已关闭 / 待禅道补录 |
| `[Bug#4]` | Navicat 连接 Docker MySQL `localhost:3307` 报 `1045 Access denied` | 3-一般 | `deploy-infra` | Sprint 1 数据库初始化 | 环境配置修复/无代码变更 | 已关闭 / 待禅道补录 |
| `[Bug#5]` | 初始化 SQL 导入 Docker MySQL 后中文呈现乱码 | 2-严重 | `deploy-infra` / 初始化 SQL | Sprint 3 联调核验 | `f7bc6b4` | 已关闭 / 待禅道补录 |
| `[Bug#6]` | Vue 3 模板 `<search>` 标签与导入的 Element Plus `Search` 图标同名冲突 | 3-一般 | `cloudmall-web` | Sprint 3 前端自测 | `9f2bda8`（开发自测即时修复，随前端首版入库） | 已关闭 / 待禅道补录 |
| `[Bug#7]` | 多个 `<LiquidGlass>` 组件实例 SVG `filterId` 重复冲突 | 2-严重 | `cloudmall-web` | Sprint 3 UI 重构 | `472252f`（重构自测即时修复，随重构提交入库） | 已关闭 / 待禅道补录 |
| `[Bug#8]` | 液态玻璃调优时 `blur(16px)` 导致容器退化回“毛玻璃”雾感 | 4-轻微 | `cloudmall-web` | Sprint 3 UI 调优 | `472252f` | 已关闭 / 待禅道补录 |
| `[Bug#9]` | 启动 `cloudmall-gateway` / `user` / `product` 立即退出（退出码 1，`NotifyCenter Start destroying Publisher`） | 1-致命 | `deploy-infra` / 服务启动 | Sprint 2~3 本地联调 | 环境配置修复/无代码变更 | 已关闭 / 待禅道补录 |
| `[Bug#10]` | 并行合并成员 B `origin/dev` 产生 3 处前端文件真实 Git 合并冲突 | 2-严重 | `cloudmall-web` | Sprint 3 分支集成 | `259a298`（后续衔接 `b47b68a`） | 已关闭 / 待禅道补录 |

> **统计汇总**：共记录真实闭环缺陷 **10 条**——按严重等级分布：致命 2 条、严重 5 条、一般 2 条、轻微 1 条；按修复类型分布：代码/SQL/合并提交修复 7 条，环境配置修复/无代码变更 3 条；闭环率 **100%**（均已完成本地修复与验证，待禅道启动后统一补录）。

---

### 2.2 逐条缺陷闭环详情

#### `[Bug#1]` IDEA 构建报错 `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#1]` |
| **标题** | IDEA 构建报错 `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN` |
| **严重等级** | 1 - 致命（阻断全工程编译） |
| **所属模块** | `deploy-infra` / 本地构建环境（全 Maven 模块受影响） |
| **发现阶段** | 阶段一（Sprint 1）：首次在 IntelliJ IDEA 中编译 CloudMall 多模块工程 |
| **复现步骤** | 1. 宿主机安装/默认指向 JDK 25；<br>2. 在 IDEA 中直接执行 Build Project 或 Maven 编译；<br>3. 注解处理器触发 Lombok 处理阶段时立即中断，抛出 `java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`。 |
| **根因分析** | 工程父 POM [pom.xml](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/pom.xml) 锁定 `<java.version>17</java.version>`，且 Spring Boot `3.2.5` 父工程依赖管理（`spring-boot-dependencies-3.2.5.pom`）固定 `<lombok.version>1.18.32</lombok.version>`。Lombok 1.18.32 访问 `javac` 内部枚举 `TypeTag` 时无法识别 JDK 25 的新版 AST 枚举结构，导致编译期注解处理崩溃。 |
| **修复方式与关联提交哈希** | **修复方式**：在 IDEA 中将 `Project SDK`、`Project language level`、`Settings → Build Tools → Maven → Runner/Importing JRE` 及 `Java Compiler` 目标字节码统一切换为 **JDK 17**，并重新加载 Maven 项目执行编译。<br>**关联提交哈希**：环境配置修复/无代码变更（代码层面 `pom.xml` 已规范声明 Java 17）。 |
| **验证状态** | **已关闭 / 待禅道补录**（切换 JDK 17 后多模块编译与注解处理恢复正常）。 |

---

#### `[Bug#2]` `CommonUtilsTest` 种子账号 BCrypt 密码校验失败

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#2]` |
| **标题** | `CommonUtilsTest` 种子账号 BCrypt 密码校验失败 |
| **严重等级** | 2 - 严重（影响登录鉴权与公共底座单元测试通过） |
| **所属模块** | `cloudmall-common`（关联 `deploy/init-sql/01_init_user.sql`） |
| **发现阶段** | 阶段一（Sprint 1）：执行公共模块单元测试 `CommonUtilsTest#testPasswordEncodeAndSeedMatch` |
| **复现步骤** | 1. 编写 `01_init_user.sql` 中 `admin`/`alice`/`bob` 的初始 BCrypt 密码哈希（明文约定为 `123456`）；<br>2. 在 [CommonUtilsTest.java](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-common/src/test/java/com/cloudmall/common/CommonUtilsTest.java) 中断言 `PasswordUtils.matches("123456", SEED_USER_PASSWORD_HASH)`；<br>3. 执行 `mvn test` 时该断言返回 `false` 导致测试失败。 |
| **根因分析** | 初始化 SQL 中预先写入的硬编码 BCrypt 哈希字符串与明文 `123456` 不匹配，导致测试校验与后续种子账号真实登录均会失败。 |
| **修复方式与关联提交哈希** | **修复方式**：调用项目工具类 `PasswordUtils.encode("123456")` 重新生成合法 BCrypt 哈希 `$2a$10$5/M2UYcaJd4F3qmxJP.a1ulXzHQfw0rSZsDxQ6dqWMieCEDZyuVqK`，同步更新 [01_init_user.sql](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/deploy/init-sql/01_init_user.sql) 第 52~54 行（`admin`/`alice`/`bob`）与 `CommonUtilsTest.java` 第 16~17 行 `SEED_USER_PASSWORD_HASH` 常量。<br>**关联提交哈希**：`2ed1d84`（初始化底座合入前本地发现并修复，随底座提交 `2ed1d84` 一并入库，无独立补丁提交）。 |
| **验证状态** | **已关闭 / 待禅道补录**（`testPasswordEncodeAndSeedMatch` 断言通过）。 |

---

#### `[Bug#3]` Knife4j 网关 `http://localhost:8080/doc.html` 报“文档请求异常”

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#3]` |
| **标题** | Knife4j 网关 `http://localhost:8080/doc.html` 报“文档请求异常” |
| **严重等级** | 2 - 严重（阻断通过统一网关查看与在线调试 4 个微服务接口文档） |
| **所属模块** | `cloudmall-gateway` |
| **发现阶段** | 阶段二（Sprint 2）：启动网关及下游服务后访问聚合接口文档页面 |
| **复现步骤** | 1. 启动 Nacos、`cloudmall-gateway` 与下游业务微服务；<br>2. 浏览器访问 `http://localhost:8080/doc.html`；<br>3. 页面提示“文档请求异常”，网关服务发现聚合配置返回空列表 `urls: []`。 |
| **根因分析** | 原 [application.yml](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-gateway/src/main/resources/application.yml) 采用 `knife4j.gateway.strategy: discover`，在当前 `spring-cloud-alibaba` + `knife4j-gateway 4.5.0` 组合下未能正确解析出下游服务 OpenAPI 文档地址，返回 `urls: []`；同时缺失带 `StripPrefix=1` 的文档专用转发路由，且 [JwtAuthGlobalFilter.java](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-gateway/src/main/java/com/cloudmall/gateway/filter/JwtAuthGlobalFilter.java) 白名单 `DOC_WHITELIST` 缺少精确匹配路径 `/v3/api-docs` 与 `/*/v3/api-docs`，导致文档 JSON 请求被鉴权或转发拦截。 |
| **修复方式与关联提交哈希** | **修复方式**：<br>1. 将 `knife4j.gateway.strategy` 由 `discover` 改为 `manual`，显式配置 4 个下游服务 `routes`（`/cloudmall-user/v3/api-docs` 等，按 `order: 1~4` 排序）；<br>2. 在 `spring.cloud.gateway.routes` 新增 4 条文档路由（`cloudmall-user-doc`、`cloudmall-product-doc`、`cloudmall-order-doc`、`cloudmall-operation-doc`），均配置 `filters: [StripPrefix=1]`；<br>3. 在 `JwtAuthGlobalFilter.DOC_WHITELIST` 补充 `/v3/api-docs` 与 `/*/v3/api-docs` 放行。<br>**关联提交哈希**：`27ef2bb`（`fix(gateway): 修复Knife4j网关聚合文档路由与白名单配置`）。 |
| **验证状态** | **已关闭 / 待禅道补录**（网关路由与白名单修复已提交至仓库主干）。 |

---

#### `[Bug#4]` Navicat 连接 Docker MySQL `localhost:3307` 报 `1045 Access denied`

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#4]` |
| **标题** | Navicat 连接 Docker MySQL `localhost:3307` 报 `1045 Access denied` |
| **严重等级** | 3 - 一般（仅影响本地 GUI 客户端排查，不影响服务自身配置） |
| **所属模块** | `deploy-infra` / 本地数据库客户端 |
| **发现阶段** | 阶段一（Sprint 1）：容器启动后使用 Navicat 检查 4 个业务数据库表结构与种子数据 |
| **复现步骤** | 1. 启动 `cloudmall-mysql` 容器（端口映射 `3307:3306`）；<br>2. 在 Navicat 新建连接，主机 `localhost`、端口 `3307`、用户 `root`，填写了与容器配置不一致的密码；<br>3. 点击“测试连接”弹窗报错 `1045 - Access denied for user 'root'@'...' (using password: YES)`。 |
| **根因分析** | 经核查 [docker-compose-infra.yml](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/deploy/docker-compose-infra.yml) 第 10 行，`MYSQL_ROOT_PASSWORD` 明确设置为 `root` 且健康检查 `mysqladmin ping -proot` 正常。报错系 Navicat 客户端侧密码填错（误用宿主机本地 MySQL 3306 实例密码），并非 Docker 容器或 MySQL 初始化故障。 |
| **修复方式与关联提交哈希** | **修复方式**：核对端口映射 `3307:3306` 与环境变量后，将 Navicat 连接密码更正为 `root` 并重新测试连接。<br>**关联提交哈希**：环境配置修复/无代码变更。 |
| **验证状态** | **已关闭 / 待禅道补录**（更正密码后正常连接并可浏览 4 库 11 表数据）。 |

---

#### `[Bug#5]` 初始化 SQL 导入 Docker MySQL 后中文呈现乱码

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#5]` |
| **标题** | 初始化 SQL 导入 Docker MySQL 后中文呈现乱码 |
| **严重等级** | 2 - 严重（影响用户昵称、地址、工单、商品名称与分类中文展示） |
| **所属模块** | `deploy-infra` / 初始化 SQL（`deploy/init-sql/`） |
| **发现阶段** | 阶段三（Sprint 3）：前端联调读取 `cloudmall_user` / `cloudmall_product` 种子数据时发现中文乱码 |
| **复现步骤** | 1. 执行 `deploy/init-sql/01_init_user.sql` ~ `04_init_operation.sql` 导入 Docker MySQL 8.0；<br>2. 在客户端或接口响应中查询 `t_user.nickname`、`t_address.province_city_area` 等中文字段；<br>3. 数据出现乱码（如“爱丽丝”“系统管理员”等字符编码异常）。 |
| **根因分析** | 尽管 `docker-compose-infra.yml` 服务端配置了 `--character-set-server=utf8mb4` 且建库建表指定了 `utf8mb4`，但 4 份初始化 SQL 脚本首行缺失 `SET NAMES utf8mb4;` 会话字符集声明。当 MySQL 客户端在非 UTF-8 默认会话字符集下导入脚本时，中文字符串被错误转码写入。 |
| **修复方式与关联提交哈希** | **修复方式**：在 `deploy/init-sql/01_init_user.sql`、`02_init_product.sql`、`03_init_order.sql`、`04_init_operation.sql` 全部 4 份脚本第 1 行统一补充 `SET NAMES utf8mb4;`，并清空重导初始化数据。<br>**关联提交哈希**：`f7bc6b4`（`fix(sql): 为初始化脚本补充SET NAMES utf8mb4修复中文乱码`）。 |
| **验证状态** | **已关闭 / 待禅道补录**（重新导入后 4 库中文字段与前端展示均正常）。 |

---

#### `[Bug#6]` Vue 3 模板 `<search>` 标签与导入的 Element Plus `Search` 图标同名冲突

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#6]` |
| **标题** | Vue 3 模板 `<search>` 标签与导入的 Element Plus `Search` 图标同名冲突 |
| **严重等级** | 3 - 一般（严重破坏商城首页搜索栏布局与视觉可用性） |
| **所属模块** | `cloudmall-web`（[HomeView.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/views/HomeView.vue)） |
| **发现阶段** | 阶段三（Sprint 3）：商城首页前端页面本地渲染自测 |
| **复现步骤** | 1. 在 `HomeView.vue` `<script setup>` 中从 `@element-plus/icons-vue` 导入 `Search` 图标；<br>2. 在 `<template>` 中使用语义化 HTML 标签 `<search>` 包裹搜索与筛选区域；<br>3. 浏览器打开商城首页时，搜索区域被 Vue 误解析渲染成一个撑满容器的巨型放大镜 SVG 图标。 |
| **根因分析** | Vue 3 `<script setup>` 模板编译器优先将标签名按大小写不敏感方式匹配已导入组件，`Search` 图标与原生 `<search>` 标签发生同名冲突，导致本应作为容器的 `<search>` 被替换为 Element Plus 的 `Search` SVG 组件。 |
| **修复方式与关联提交哈希** | **修复方式**：将模板容器标签改为 `<div role="search" aria-label="商品搜索与筛选">`（保持无障碍语义），同时将图标导入重命名为 `Search as SearchIcon` 并显式在 `<el-icon><SearchIcon /></el-icon>` 中调用（见 `HomeView.vue` 第 92、106、158、306 行）。<br>**关联提交哈希**：`9f2bda8`（开发自测即时修复，随成员 A 前端首版提交 `9f2bda8` 一并入库，无独立补丁提交）。 |
| **验证状态** | **已关闭 / 待禅道补录**（首页搜索筛选栏恢复正常渲染与图标尺寸）。 |

---

#### `[Bug#7]` 多个 `<LiquidGlass>` 组件实例 SVG `filterId` 重复冲突

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#7]` |
| **标题** | 多个 `<LiquidGlass>` 组件实例 SVG `filterId` 重复冲突 |
| **严重等级** | 2 - 严重（导致同页多个液态玻璃容器光学折射滤镜互相覆盖或失效） |
| **所属模块** | `cloudmall-web`（[LiquidGlass.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/components/LiquidGlass.vue)） |
| **发现阶段** | 阶段三（Sprint 3）：重构为 Apple Liquid Glass 并同屏挂载顶栏、卡片等多个 `<LiquidGlass>` 实例 |
| **复现步骤** | 1. 将 `let instanceCounter = 0` 写在 `<script setup>` 作用域内，每次初始化生成 `liquid-glass-filter-${instanceCounter}`；<br>2. 同页同时渲染顶栏与多个内容卡片组件；<br>3. 检查 DOM 发现多个 `<filter id="liquid-glass-filter-1">` ID 重复，CSS `backdrop-filter: url(#liquid-glass-filter-1)` 全部引用首个滤镜定义，引发尺寸畸变或折射错位。 |
| **根因分析** | Vue 3 `<script setup>` 内的代码会在**每个组件实例创建时**重新执行一次，因此局部变量 `instanceCounter` 每次都被重置为 `0` 后自增为 `1`，无法生成页面级唯一 ID。 |
| **修复方式与关联提交哈希** | **修复方式**：在 `LiquidGlass.vue` 中新增独立的模块级 `<script>` 块（第 120~122 行）定义 `let instanceCounter = 0`，并在 `<script setup>` 内（第 158~159 行）自增生成唯一 `filterId = \`liquid-glass-filter-${instanceCounter}\``，确保所有实例拥有全局唯一 SVG 滤镜 ID。<br>**关联提交哈希**：`472252f`（组件重构自测即时修复，随液态玻璃重构提交 `472252f` 一并入库，无独立补丁提交）。 |
| **验证状态** | **已关闭 / 待禅道补录**（同页多实例 `filterId` 严格递增唯一，折射与色散各自独立）。 |

---

#### `[Bug#8]` 液态玻璃调优时 `blur(16px)` 导致容器退化回“毛玻璃”雾感

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#8]` |
| **标题** | 液态玻璃调优时 `blur(16px)` 导致容器退化回“毛玻璃”雾感 |
| **严重等级** | 4 - 轻微（视觉质感偏差，不影响核心功能逻辑） |
| **所属模块** | `cloudmall-web`（[LiquidGlass.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/components/LiquidGlass.vue)、[App.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/App.vue)、[glass.css](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/styles/glass.css)） |
| **发现阶段** | 阶段三（Sprint 3）：前端液态玻璃视觉重构与参数调优 |
| **复现步骤** | 1. 调试液态玻璃容器背景滤镜时将模糊半径调至 `blur(16px)` 并叠加偏厚白色底色遮罩；<br>2. 在浏览器查看卡片与顶栏；<br>3. 容器呈现不透明白雾状，失去 Apple Liquid Glass 应有的通透折射与色彩穿透效果，退化为普通毛玻璃（Glassmorphism）。 |
| **根因分析** | `blur` 模糊半径过大加上高不透明度白色遮罩吞没了 SVG 位移折射（`feDisplacementMap`）和 RGB 色散边缘细节，同时缺乏高饱和背景色彩流动层以体现透明折射对比度。 |
| **修复方式与关联提交哈希** | **修复方式**：<br>1. 将 `LiquidGlass.vue` 的默认 `blurAmount` 回退并收敛至 `2.5`（第 140~143 行），保留 `saturate(165%) brightness(1.05)` 与光学折射滤镜叠加；<br>2. 在 `App.vue` 独立挂载 `.glass-ambient-canvas` 与 `.glass-aurora-stream`（cyan/indigo/rose/mint 四色流光层），与玻璃表面渐变层（`glass.css` 中 `rgba(255,255,255,0.14~0.34)` 低遮罩）解耦分离，兼顾通透液态质感与文字可读性。<br>**关联提交哈希**：`472252f`（`style(web): 重构为Apple Liquid Glass透明液态玻璃与动态彩色流光背景`）。 |
| **验证状态** | **已关闭 / 待禅道补录**（已呈现通透折射高光与动态流光层次）。 |

---

#### `[Bug#9]` 启动 `cloudmall-gateway` / `user` / `product` 立即退出（退出码 1，`NotifyCenter Start destroying Publisher`）

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#9]` |
| **标题** | 启动 `cloudmall-gateway` / `user` / `product` 立即退出（退出码 1，`NotifyCenter Start destroying Publisher`） |
| **严重等级** | 1 - 致命（阻断本地微服务集群联调与功能验证） |
| **所属模块** | `deploy-infra` / 本地微服务运行时 |
| **发现阶段** | 阶段二~三（Sprint 2~3）：本地冷启动微服务端到端联调 |
| **复现步骤** | 1. 在 Docker Desktop 未启动的情况下直接运行 `cloudmall-gateway`、`cloudmall-user` 或 `cloudmall-product`；<br>2. 控制台启动数秒后输出 Nacos 客户端销毁日志 `NotifyCenter Start destroying Publisher`；<br>3. JVM 进程随即异常退出，退出码为 `1`。 |
| **根因分析** | Docker Desktop 引擎未运行，导致基础编排容器 `cloudmall-nacos`（`8848` / `9848`）与 `cloudmall-mysql`（`3307`）均处于离线不可达状态。微服务启动时注册 Nacos 及初始化数据源连接失败，触发 Spring 容器销毁与 `NotifyCenter` 发布者回收。 |
| **修复方式与关联提交哈希** | **修复方式**：先启动 Docker Desktop，再执行 `docker compose -f deploy/docker-compose-infra.yml up -d`，等待 `cloudmall-mysql` 健康检查通过与 `cloudmall-nacos` 控制台（`http://localhost:8848/nacos`）就绪后，按 `gateway → user/product/order/operation` 顺序重新启动服务。<br>**关联提交哈希**：环境配置修复/无代码变更。 |
| **验证状态** | **已关闭 / 待禅道补录**（确认依赖服务就绪后 3 服务均可稳定注册至 Nacos 并响应请求；该前置条件同步写入部署排查文档）。 |

---

#### `[Bug#10]` 并行合并成员 B `origin/dev` 产生 3 处前端文件真实 Git 合并冲突

| 字段 | 内容 |
| :--- | :--- |
| **缺陷编号** | `[Bug#10]` |
| **标题** | 并行合并成员 B `origin/dev` 产生 3 处前端文件真实 Git 合并冲突 |
| **严重等级** | 2 - 严重（阻断前后端全量代码集成与统一打包） |
| **所属模块** | `cloudmall-web`（[router/index.js](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/router/index.js)、[AdminLayout.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/views/AdminLayout.vue)、[LoginView.vue](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/cloudmall-web/src/views/LoginView.vue)） |
| **发现阶段** | 阶段三（Sprint 3）：将成员 B 远端 `origin/dev`（`75874a4`，含订单/运营服务及前端）合入本地 `dev`（`baf5da7`，含液态玻璃 UI 重构） |
| **复现步骤** | 1. 成员 A 完成前端液态玻璃重构并合并至本地 `dev`（`baf5da7`）；<br>2. 成员 B 在远端 `origin/dev`（`75874a4`）同步新增 `CartView`/`CheckoutView`/`OrdersView`/`CouponsView` 与 `AdminDashboardView`/`AdminOrdersView`/`AdminCouponsView` 并修改了路由、后台布局与登录页；<br>3. 执行 `git merge origin/dev` 时上述 3 个前端文件发生真实内容冲突并暂停合并。 |
| **根因分析** | 两位成员在各自并行分支中同时改动了路由表结构、后台侧边栏布局与登录跳转逻辑：成员 A 侧保留了 `ShopLayout` / `AdminLayout` 液态玻璃外壳与“成员 B 路由预留”注释，默认后台入口指向 `/admin/products`；成员 B 侧基于初始简版深色布局注册了订单/优惠券/数据看板路由，并将管理员登录后跳转改为 `/admin/dashboard`。 |
| **修复方式与关联提交哈希** | **修复方式**：逐文件手工解决 3 处冲突，不盲目 `ours`/`theirs`：<br>1. `router/index.js`：保留 `ShopLayout` 液态玻璃主壳与路由守卫，整合全部 **9 个前台子路由**（`home`、`product-detail`、`profile`、`addresses`、`tickets`、`cart`、`checkout`、`orders`、`coupons`）与全部 **7 个后台子路由**（`dashboard`、`orders`、`coupons`、`products`、`categories`、`users`、`tickets`），并将 `/admin` 重定向及已登录管理员守卫统一指向 `/admin/dashboard`；<br>2. `AdminLayout.vue`：保留液态玻璃侧边栏与响应式抽屉外壳，将品牌链接改为 `/admin/dashboard`，并挂齐 4 个业务管理菜单 + 3 个运营/交易菜单（共 7 项）；<br>3. `LoginView.vue`：保留双栏液态玻璃登录/注册界面与体验账号填充逻辑，整合 `resolveRedirect(user)`，管理员无指定 `redirect` 时默认进入 `/admin/dashboard` 并更新欢迎提示。<br>**关联提交哈希**：`259a298`（`merge: 合并 origin/dev 成员B订单与运营服务及前端，解决3处前端路由与布局冲突`；合并父提交 `baf5da7` 与 `75874a4`；后续 `b47b68a` 进一步打通全链路入口与购物车角标同步）。 |
| **验证状态** | **已关闭 / 待禅道补录**（无遗留冲突标记，9 前台 + 7 后台路由与登录跳转已完整整合）。 |

---

## 三、禅道缺陷录入与实训报告截图清单

针对课程非试卷考核 **60% 作品设计报告** 中的工程管理与测试过程佐证要求（建议统一存放在 `docs/images/`，便于与 [REPORT_PROGRESS.md](file:///e:/01_CodeProjects/02_PersonalProjects/CloudMall/docs/REPORT_PROGRESS.md) 对接），启动 `http://localhost:8090` 完成补录后请按以下清单采集截图：

| 序号 | 截图文件建议命名 | 禅道页面路径 / 截图内容 | 关键校验要素（避免空图/漏要素） | 报告对应章节 |
| :---: | :--- | :--- | :--- | :--- |
| 1 | `zentao-dashboard.png` | **地盘 / 项目 → 仪表盘总览图** | 清晰显示产品名称 `CloudMall 云购微服务电商平台`、迭代进度、未解决/已关闭 Bug 统计卡、任务完成概览 | 第 8 章 / 第 9 章 |
| 2 | `zentao-bug-list-closed.png` | **测试 → Bug → 已关闭列表图** | 同屏展示 `[Bug#1]` ~ `[Bug#10]` 全部 10 条记录（含编号、标题、严重等级、所属模块、创建/解决人、状态为“已关闭”） | 第 8 章（缺陷闭环统计） |
| 3 | `zentao-bug-detail-commit.png` | **测试 → Bug → 单条 Bug 详情关联提交图** | 优先选取 `[Bug#3]`（`27ef2bb`）或 `[Bug#10]`（`259a298`）：截出完整复现步骤、根因分析、解决方案、关联真实 Git 提交哈希及“已关闭”流转历史 | 第 8 章 / 第 9 章（协同追溯） |
| 4 | `zentao-testcase-pass.png` | **测试 → 用例 / 测试单 → 测试用例执行通过图** | 体现核心用例（如登录鉴权、地址工单流转、商品检索与双实例轮询、防超卖扣库存、越权 403 与 `/internal/**` 隔离）执行结果全部为“通过（Pass）” | 第 8 章（系统测试验证） |
| 5 | `zentao-burndown.png` | **执行 → 燃尽图 / 迭代进度图** | 展示 Sprint 1~4 迭代剩余任务/工时下降曲线或阶段任务看板列（未开始/进行中/已完成） | 第 1 章进度回顾 / 第 9 章工程规范 |

### 补录实操顺序建议（约 15~20 分钟完成）

1. **启容器**：运行 `docker compose -f deploy/docker-compose-infra.yml up -d cloudmall-zentao`，确认 `http://localhost:8090` 可访问；
2. **建框架**：按第一节清单建产品、成员 A/B 账号、8 个模块与 4 个迭代；
3. **导用例**：将 `testing/postman/CloudMall_API_Collection.json` 中的 5 组断言及 `CloudMall_课程设计报告.md` 第 8 章用例录入禅道“用例”并执行标记通过；
4. **录缺陷**：按第二节 `[Bug#1]` ~ `[Bug#10]` 逐条新建 → 填复现步骤与根因 → 标记解决（备注栏填核实后的真实提交哈希或“环境配置修复/无代码变更”）→ 回归关闭；
5. **留图入档**：按上表采集 5 张高清 PNG 存入 `docs/images/`，并在报告最终 Word/PDF 版中配图注与文字分析引用。
