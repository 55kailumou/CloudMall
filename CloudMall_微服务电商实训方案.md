# 项目方案：云购微服务电商平台（CloudMall）

## 一、 项目基本信息

- **项目名称**：云购微服务电商平台（CloudMall）
- **工程/包名前缀**：`cloudmall` / `com.cloudmall`
- **团队规模**：2 人（成员 A、成员 B）
- **项目定位**：前后端分离的企业级轻量 B2C 微服务电商系统（含买家前台商城 + 商家/管理员后台 + ECharts 经营数据看板）。
- **核心设计原则**：服务职责边界清晰、**按服务独立分库（禁止跨库 JOIN）**、跨服务统一通过 OpenFeign 通信、统一网关鉴权、全流程 Docker 容器化部署 + 禅道缺陷闭环。
- **课程考核模块映射**：严格对应《非试卷考核方案》四大业务模块——**客户管理**（`cloudmall-user` 用户与地址簿）、**服务管理**（`cloudmall-user` 客服/售后工单 + `cloudmall-product` 商品与库存服务 + `cloudmall-order` 订单履约服务）、**营销管理**（`cloudmall-operation` 优惠券模块）、**ECharts 数据统计模块**（`cloudmall-operation` 经营看板）。

---

## 二、 技术选型与版本矩阵（严格兼容组合）

| 层次 | 技术组件 | 推荐版本 | 选型依据（可直接写入报告） |
| :--- | :--- | :--- | :--- |
| **运行与构建** | JDK / Maven | JDK 17 (LTS) / Maven 3.9 | 长期支持版本，Spring Boot 3 官方基线 |
| **后端核心框架** | Spring Boot | `3.2.5` | 简化配置、内置 Tomcat，生态成熟稳定 |
| **微服务体系** | Spring Cloud / Spring Cloud Alibaba | `2023.0.1` / `2023.0.1.0` | 官方严格匹配 Boot 3.2，覆盖注册/路由/调用/负载均衡 |
| **注册与配置中心** | Nacos Server | `2.3.2` | 国产主流微服务注册中心，可视化控制台便于答辩演示 |
| **网关与调用** | Spring Cloud Gateway + OpenFeign + LoadBalancer | 随 Cloud 托管 | 统一入口路由鉴权、声明式跨服务调用与客户端负载均衡 |
| **数据持久层** | MyBatis-Plus + MySQL | `3.5.7` (`spring-boot3-starter`) / MySQL `8.0` | 封装通用 CRUD 同时支持自定义 XML 复杂查询 |
| **定时任务** | Quartz (`spring-boot-starter-quartz`) | 随 Boot 托管 | 支持 Cron 表达式，用于超时关单与每日统计聚合 |
| **接口文档** | Knife4j (OpenAPI 3 / Swagger) | `4.5.0` | 自动生成交互式接口文档，支持网关聚合 |
| **前端表现层** | Vue 3 + Vite + Element Plus + Pinia + Axios + ECharts | Vue `3.4` / EP `2.7` / ECharts `5.5` | 主流前后端分离方案，组件丰富、可视化能力强 |
| **测试与质量** | JUnit 5 + Postman + JMeter + 禅道开源版 | JMeter `5.6` / `easysoft/zentao` | 覆盖单元测试、接口测试、并发压测与缺陷回归闭环 |
| **协作与部署** | Git / GitHub + Docker / Docker Compose + Nginx | Docker Compose v2 | 分支协同留痕、一键编排容器化部署 |

---

## 三、 微服务架构与 2 人对称分工

### 1. 工程多模块结构（Maven 聚合工程）

```text
cloudmall/
├── cloudmall-common        # 公共模块（统一 Result、全局异常、JWT、AOP日志注解、公共枚举/DTO）
├── cloudmall-gateway       # 统一网关（端口 8080：路由转发、JWT鉴权、跨域、负载均衡）
├── cloudmall-user          # [成员A] 用户与认证微服务（端口 8081）
├── cloudmall-product       # [成员A] 商品与库存微服务（端口 8082，演示负载均衡可启 8092）
├── cloudmall-order         # [成员B] 购物车与订单交易微服务（端口 8083）
├── cloudmall-operation     # [成员B] 营销优惠券与数据统计微服务（端口 8084）
├── cloudmall-web           # Vue 3 + Element Plus 前端工程（买家前台 + 管理员后台）
└── deploy/                 # docker-compose.yml、各服务 Dockerfile、SQL 初始化脚本
```

### 2. 服务调用拓扑

```text
Vue3 + Element Plus (Nginx :80)
        │  Ajax / JSON + Authorization: Bearer <JWT>
        ▼
cloudmall-gateway (:8080)  ◄──►  Nacos (:8848 / :9848)
  ├── /api/user/**       ──► cloudmall-user (:8081)       ──► DB: cloudmall_user
  ├── /api/product/**    ──► cloudmall-product (:8082/92) ──► DB: cloudmall_product
  ├── /api/order/**      ──► cloudmall-order (:8083)      ──► DB: cloudmall_order
  └── /api/operation/**  ──► cloudmall-operation (:8084)  ──► DB: cloudmall_operation

跨服务 OpenFeign 调用链路（内部接口统一使用 `/internal/**` 前缀，网关不对外暴露）：
- order ──Feign──► product  （校验商品上架状态、原子扣减库存、超时/取消回滚库存）
- order ──Feign──► user     （下单校验收货地址归属、获取地址快照）
- order ──Feign──► operation（下单核销优惠券、取消返还优惠券）
- operation ──Feign──► order / product / user（汇总经营指标供 ECharts 看板展示）
- product ──Feign──► user   （管理端商品列表/详情回显创建人/操作人昵称，成员 A 可独立跑通服务间 Feign 闭环）
- user ──Feign──► order / operation（个人中心首页聚合待支付/待收货订单数与可用优惠券数，带异常容错降级；提交售后工单关联订单时校验订单归属）
```

### 3. 2 人工作量与考核点对称分配

| 归属 | 负责模块（后端 + 对应前端页面） | 核心功能点 | 个人报告核心技术亮点 |
| :--- | :--- | :--- | :--- |
| **共同建设** | `cloudmall-common`、`cloudmall-gateway`、项目脚手架、Docker 编排 | 统一响应封装、网关路由与 JWT 全局过滤、公共错误码、基础环境搭建 | 总体架构设计、统一规范约定、Git 协作 |
| **成员 A** | **`cloudmall-user`** + **`cloudmall-product`**<br>前端：登录注册、个人中心/地址簿、我的工单、商城首页与商品详情、后台用户/分类/商品管理与客服工单处理 | 1. 注册/登录（BCrypt 加密 + JWT）、角色权限（`USER`/`ADMIN`）、地址 CRUD<br>2. 商品分类、商品 CRUD、上下架状态流转、多条件搜索与分页<br>3. 提供内部 Feign 接口：原子扣减库存、回滚库存、地址/用户信息校验<br>4. 客服/售后工单（提交、受理、回复与状态流转）与个人中心跨服务概览聚合 | - Spring AOP 统一操作日志切面<br>- 敏感数据脱敏（手机号掩码）与安全鉴权<br>- **乐观锁/条件更新防超卖**（`WHERE stock >= count`）<br>- **OpenFeign 双向协同与容错降级**（兼任内部接口提供方与主动调用方，下游异常时降级返回默认值保障主链路可用）<br>- **商品与工单双状态机校验**（明确库存与状态流转规则）<br>- **双实例部署验证负载均衡**（8082 + 8092） |
| **成员 B** | **`cloudmall-order`** + **`cloudmall-operation`**<br>前端：购物车、结算确认页、我的订单、后台订单发货管理、优惠券管理与 **ECharts 统计大屏** | 1. 购物车管理、下单结算、模拟支付、发货/确认收货/取消订单<br>2. 满减优惠券发放/领取/核销<br>3. **ECharts 看板**：近 7 日销售额折线图、分类销量饼图、热门商品 Top5 柱状图、订单状态分布 | - **订单完整状态机校验**（防非法状态跳转）<br>- **OpenFeign 跨服务协同 + 异常补偿回滚**（下单失败自动回滚库存与优惠券）<br>- **Quartz 双定时任务**：超时未支付自动关单回滚库存 + 每日销售数据聚合快照 |

> **分工优势**：2 人各管 2 个高内聚微服务 + 对应前端页面 + 独立数据库，代码目录与 Git 提交完全不打架，演示时可各自完整讲解自己的微服务闭环，期末报告的详细设计、实现与测试章节天然有清晰区分度。

---

## 四、 数据库分库设计（1 个 MySQL 实例，4 个独立 Schema）

严格遵守微服务数据自治原则，共 11 张核心表，精简且业务完整：

1. **`cloudmall_user`（成员 A）**
   - `t_user`（id, username, password_hash, nickname, phone, role[`USER`/`ADMIN`], status, create_time, update_time）
   - `t_address`（id, user_id, receiver_name, receiver_phone, province_city_area, detail_address, is_default）
   - `t_service_ticket`（id, ticket_no, user_id, order_no, type[`咨询`/`退换货`/`投诉`], title, content, status[`0待处理`/`1处理中`/`2已解决`/`3已关闭`], reply_content, handler_id, create_time, update_time）
2. **`cloudmall_product`（成员 A）**
   - `t_category`（id, name, parent_id, sort_order, status）
   - `t_product`（id, category_id, name, subtitle, price, stock, sales, image_url, status[`0下架`/`1上架`], description, create_time, update_time）
3. **`cloudmall_order`（成员 B）**
   - `t_cart_item`（id, user_id, product_id, quantity, checked, create_time）
   - `t_order`（id, order_no, user_id, total_amount, discount_amount, pay_amount, coupon_record_id, status[`0待支付`/`1已支付待发货`/`2已发货`/`3已完成`/`4已取消`], receiver_snapshot_json, pay_time, expire_time, create_time）
   - `t_order_item`（id, order_id, order_no, product_id, product_name, product_image, unit_price, quantity, subtotal）
4. **`cloudmall_operation`（成员 B）**
   - `t_coupon`（id, name, threshold_amount, discount_amount, total_count, remaining_count, start_time, end_time, status）
   - `t_coupon_record`（id, coupon_id, user_id, order_no, status[`0未使用`/`1已使用`/`2已过期`], receive_time, use_time）
   - `t_daily_stats`（id, stat_date, order_count, paid_amount, new_user_count, canceled_count, update_time — 由 Quartz 定时写入，供 ECharts 快速查询）

#### 关键约束与索引设计规范（命中详细设计 5 分）
- **全局规范**：各表主键统一采用 `BIGINT` 自增或雪花 ID，严格按库隔离、禁止跨库外键；金额字段统一使用 `DECIMAL(10,2)` 防止浮点精度丢失。
- **`cloudmall_user`**：`t_user` 建 `uk_username` 唯一索引与 `idx_phone` 普通索引；`t_address` 建 `idx_user_id`；`t_service_ticket` 建 `uk_ticket_no` 与 `idx_user_status(user_id, status)` 联合索引。
- **`cloudmall_product`**：`t_category` 建 `idx_parent_sort(parent_id, sort_order)`；`t_product` 建 `idx_category_status(category_id, status)`（覆盖前台分类上架商品分页查询）与 `idx_sales`（热门排行），`price` 用 `DECIMAL(10,2)` 并配合业务/SQL `stock >= 0` 防负库存约束。
- **`cloudmall_order`**：`t_cart_item` 建 `uk_user_product(user_id, product_id)` 防止同商品重复行；`t_order` 建 `uk_order_no`、`idx_user_status(user_id, status)` 与 `idx_status_expire(status, expire_time)`（支撑 Quartz 超时扫描）；`t_order_item` 建 `idx_order_id`。
- **`cloudmall_operation`**：`t_coupon_record` 建 `idx_user_status(user_id, status)` 与 `idx_coupon_id`；`t_daily_stats` 建 `uk_stat_date` 保证每日统计快照幂等写入。

---

## 五、 关键工程设计（直接命中高分评分细则）

1. **状态机控制（订单 + 商品 + 客服工单）**
   - 订单状态仅允许合法迁移：`待支付(0) → 已支付(1) → 已发货(2) → 已完成(3)`；`待支付(0) → 已取消(4)`（用户手动取消或 Quartz 超时自动取消），其余非法跳转直接抛业务异常 `INVALID_ORDER_STATE`。
   - 商品状态流转与业务约束：`下架(0) ⇄ 上架(1)`，规定库存为 `0` 禁止上架、下架(`0`)后禁止加入购物车及下单/扣库存、上架(`1`)状态禁止物理删除。
   - 客服工单状态流转：`待处理(0) → 处理中(1) → 已解决(2) → 已关闭(3)`，禁止逆向跳转或重复关闭。
2. **权限控制与安全隐私**
   - 网关统一校验 JWT，将 `X-User-Id`、`X-User-Role` 透传给下游微服务；管理员接口（商品上架、订单发货、看板统计）统一校验 `ADMIN` 角色。
   - 密码强制 BCrypt 哈希存储；接口返回的手机号做脱敏处理；AOP 日志自动过滤密码等敏感字段。
3. **跨服务协同与一致性保障（补偿机制 + 容错降级）**
   - **内部接口安全约定**：所有供 Feign 调用的内部接口统一以 `/internal/**` 开头，Gateway 不配置对外转发规则，避免外部绕过业务校验直接调用扣减库存等内部接口。
   - **下单写链路与异常补偿**：校验地址（调 `user`）→ 校验商品并原子扣减库存（调 `product`）→ 核销优惠券（调 `operation`，若使用）→ 落库创建订单（`order`）。任一后续步骤失败，捕获异常并显式调用库存回滚/优惠券返还接口，保证最终一致；同时防超卖通过单条 SQL 条件更新 `UPDATE t_product SET stock = stock - #{qty} WHERE id = #{id} AND stock >= #{qty} AND status = 1` 实现。
   - **成员 A 跨服务读聚合与容错降级**：`user` 个人中心聚合调用 `order` / `operation` 查询待办订单数与可用优惠券数时，捕获 Feign 异常并降级返回默认值（如 `0`），确保弱依赖故障不拖垮核心页面；`product` 调用 `user` 获取操作人昵称实现服务间解耦回显。
4. **Quartz 定时任务（2 个真实业务场景）**
   - `OrderTimeoutCancelJob`（每 1 分钟扫描）：找出 `status = 0 AND expire_time < NOW()` 的超时订单，批量取消并 Feign 回滚商品库存与优惠券。
   - `DailyStatsAggregationJob`（每日凌晨 + 支持手动触发演示）：通过 Feign 汇总订单/用户/商品指标写入 `t_daily_stats`，支撑 ECharts 趋势图表。
5. **Spring AOP 与全局异常处理**
   - 在 `cloudmall-common` 实现 `@OperationLog` 切面（记录接口耗时、操作人、路径与异常状态）与 `@RestControllerAdvice` 全局异常处理器（统一返回 `{ code, message, data, timestamp }`）。

---

## 六、 测试、压测、禅道与 Docker 部署闭环

### 1. 测试体系（支撑期末 15 分“系统测试与结果分析”）
- **JUnit 5 单元测试**：覆盖库存防超卖逻辑、订单状态机流转、优惠券满减计算、JWT 校验等核心 Service 方法（含正常/异常/边界用例）。
- **Knife4j + Postman 接口测试**：按服务整理 Postman Collection，覆盖正常下单、库存不足、越权访问管理接口、跨服务调用失败等场景。
- **JMeter 压力测试**：对“商品分页查询”和“高并发抢购/下单扣库存”2 个核心接口做 50 / 100 并发线程压测，记录 TPS、平均响应时间、错误率，验证**无超卖**并导出聚合报告截图。
- **禅道缺陷跟踪（Docker 运行 `easysoft/zentao`）**：
  - 建 2 个组员账号，录入模块需求、开发任务与核心测试用例；
  - 记录联调与压测期间真实发现的 **8~12 条缺陷**（如网关跨域、Feign 丢失请求头、库存并发问题、状态跳转漏校验等），走完“指派 → 修复 → 回归关闭”闭环并截图留证。

### 2. Docker 容器化部署（支撑平时微服务综合 + 期末部署 5 分）
- 提供两套编排文件（开发与上线均可复用）：
  - `deploy/docker-compose-infra.yml`：一键启动 **MySQL 8.0**（自动执行 `init-sql/` 下 4 个分库建表+测试数据脚本）、**Nacos 2.3.2**（单机模式）、**禅道开源版**。
  - `deploy/docker-compose-app.yml`：一键构建并启动 `gateway`、`user`、`product`（可配双实例验证负载均衡）、`order`、`operation` 以及 `web`（Nginx 反向代理 `/api` 到网关）。
- **标准启动顺序**：`MySQL → Nacos → 4 个业务微服务 → Gateway → Nginx 前端`。
- **运行验证与常见故障处理记录（对应部署 5 分中的 1 分）**：
  - 明确列出环境版本、关键配置项及启动后验证步骤（Nacos 控制台服务实例列表全亮、Gateway 路由转发、前端登录与下单全链路验证）。
  - 开发与联调阶段同步沉淀典型排错日志（Nacos `9848` gRPC 端口未映射、MyBatis-Plus Boot 3 依赖误用、网关跨域重复头、Feign 请求头丢失、MySQL 时区/UTF-8 字符集问题），直接复用至禅道缺陷闭环与期末报告排错章节。

---

## 七、 Git 协作规范与 2 周推进计划

### 1. Git 分支约定
- `main`：稳定演示/发布分支（保护分支，只接受合并）
- `dev`：日常联调集成分支
- `feat/memberA-user`、`feat/memberA-product`、`feat/memberB-order`、`feat/memberB-operation`：个人开发分支
- Commit 规范：`feat:` / `fix:` / `docs:` / `test:` / `chore:`（修复禅道 Bug 时带上编号，如 `fix(order): 修复超时关单未回滚优惠券问题 [Bug#4]`）。
- **版本冲突解决实战留痕**：对应考核内容“基于 GitHub 的版本管理（5）版本冲突的解决方法”，开发过程中与成员 B 协同刻意制造并解决 1 次真实合并冲突（如双方同时修改公共错误码枚举或 `README.md`），完整保留冲突标记、协商解决过程与提交日志截图写入报告。

### 2. 2 周里程碑（14 天节奏）
- **Day 1~2（设计定型）**：拉起基础设施 Docker（MySQL + Nacos + 禅道）；确定表结构与跨服务 Feign 接口契约；搭建父工程、`common` 与 `gateway`；在禅道录入任务分工。
- **Day 3~6（并行开发）**：成员 A 完成 `user` + `product` 后端及对应前端；成员 B 完成 `order` + `operation`（含 Quartz + ECharts）后端及对应前端。
- **Day 7~8（联调与治理验证）**：全链路打通下单/支付/发货/超时关单；跑通双实例 `product` 负载均衡验证；整理 Knife4j 文档。
- **Day 9~10（测试、压测与容器化）**：补齐 JUnit 单元测试、Postman 接口集、JMeter 压测；走完禅道 Bug 提单与回归关闭；完成全套 Docker Compose 一键部署验证。
- **Day 11~14（图表规范、报告与答辩演练）**：按 100 分细则各自撰写课程设计报告（共享架构总述，独立详设/实现/测试/个人贡献），补齐标准 **UML 与工程图表**（用例图、系统架构图、分库 ER 图、核心业务时序图、订单/商品/工单状态转换图，统一图表编号与参考文献格式），并针对大纲要求做好**现场提问与代码修改检查**演练。

---

## 八、 关键避坑提醒（供开发阶段直接核对）

1. **MyBatis-Plus 依赖坑**：Spring Boot 3.2 必须引入 `mybatis-plus-spring-boot3-starter`，不要引旧版 `mybatis-plus-boot-starter`。
2. **Nacos 2.x 端口坑**：Docker 映射 Nacos 时必须同时映射 `8848` 和 `9848`（gRPC 端口），否则客户端注册会报错。
3. **Feign 透传用户信息**：如果内部调用需要当前用户上下文，配一个 `RequestInterceptor` 或直接通过方法参数显式传 `userId`（显式传参更清晰、不易出错，且兼容 Quartz 定时任务无 HTTP 请求上下文的场景）。
4. **Quartz 存储选择**：演示与单机部署建议用 `RAMJobStore`（配置最简，不会在业务库多出 11 张 `QRTZ_*` 系统表污染 ER 图），在报告技术选型中说明单机用内存存储、集群生产可无缝切换 JDBC 持久化即可。

---

## 九、 考核评分项映射自查表

| 考核评分项（期末 100 分） | 本方案对应落地证据 |
| :--- | :--- |
| 报告结构及完整性（10 分） | 按“概述 → 需求 → 选型 → 架构 → 详设 → 测试 → 部署 → 总结”组织，代码/设计与报告一一对应 |
| 需求分析（15 分） | `USER`/`ADMIN` 双角色、完整业务规则与状态机、版本匹配的技术选型依据表 |
| 微服务总体架构设计（15 分） | 4 个独立 Schema 分库设计、Nacos 注册、Gateway 路由、Feign 调用、双实例负载均衡截图 |
| 详细设计与实现（20 分） | 数据库约束与索引设计、订单/商品/工单状态机校验、网关 JWT + 角色鉴权、AOP/全局异常、条件更新防超卖 + 双向 Feign 协同与降级回滚 |
| 系统测试与结果分析（15 分） | JUnit 5 单元测试 + Postman 接口集 + JMeter 压测报告 + 禅道 Bug 修复与回归关闭截图 |
| 部署与运行说明（5 分） | `docker-compose-infra.yml` + `docker-compose-app.yml` + `init-sql/` + 启动顺序、验证步骤与常见故障排错说明 |
| 图表与文档规范（5 分） | 统一编号的架构图、UML 用例图、时序图、状态转换图、分库 ER 图与数据表；规范术语与排版；引用教材与官方文档的规范参考文献 |
| 团队协作与个人贡献（5 分） | GitHub 分支提交与版本冲突解决记录 + 禅道成员任务看板 + 成员 A/B 各自 2 个独立微服务的完整闭环 |
| 创新性与工程实践价值（5 分） | 库存防超卖、跨服务补偿回滚与降级、Quartz 超时关单与数据快照、ECharts 经营看板 |
| 技术感悟与职业思想（5 分） | 结合 BCrypt 加密、手机号脱敏、网关鉴权、版权规范及真实排错经验撰写，不写空话 |
| **合计（100 分）** | **10 + 15 + 15 + 20 + 15 + 5 + 5 + 5 + 5 + 5 = 100 分（10 项评分细则全覆盖）** |

> **课程总评提醒**：`总成绩（100%）= 平时成绩 40%（工程基础与系统设计 8% + 分层架构与系统开发 12% + 微服务架构与综合应用 20%）+ 期末课程设计报告 60%`；且答辩环节包含**现场提问与代码修改检查**，各层代码结构与注释需保持清晰可定位。
