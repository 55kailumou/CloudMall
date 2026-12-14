# 成员B交付说明（订单域 + 运营域）

> 对应实训方案：成员B订单与运营服务开发任务
> 分支：`feat/memberB-order`、`feat/memberB-operation`（均已推送并合入 `dev`）

## 一、完成范围

### 1. cloudmall-order（端口 8083，库 cloudmall_order）
| 模块 | 内容 |
| --- | --- |
| 购物车 `t_cart_item` | 列表/加购/改数量/勾选/删除/清空 |
| 订单 `t_order` `t_order_item` | 预览、下单（快照、库存扣减、优惠券核销、金额计算）、支付、取消、确认收货、详情/分页、超时自动关单 |
| 管理端 | 订单分页（按状态/订单号 keyword）、状态分布、发货、详情 |
| 内部接口（供运营域 Feign） | `GET /internal/orders/statistics`、`GET /internal/orders/status-distribution`、`POST /internal/orders/close-timeout` |
| 定时任务 | Quartz 超时关单（每 5 分钟，可配置 `order.timeout-close.cron`） |

### 2. cloudmall-operation（端口 8084，库 cloudmall_operation）
| 模块 | 内容 |
| --- | --- |
| 优惠券 `t_coupon` `t_coupon_record` | 领券（库存/限领/重复校验）、我的优惠券、下单核销、取消返还、过期状态刷新 |
| 每日统计 `t_daily_stats` | 每日经营统计聚合（订单量/销售额/新增用户/取消数）、近 7 天趋势、商品销量 Top10、分类销量、看板汇总 |
| 管理端 | 优惠券 CRUD/启停/补货、领券记录分页（按 couponId/userId/status）、统计聚合手动触发、看板看板 |
| 内部接口（供订单域 Feign） | `POST /internal/coupons/verify`、`POST /internal/coupons/return`、`GET /internal/coupons/user-ids`、`GET /internal/coupons/{id}` |
| 定时任务 | Quartz 每日统计汇总（默认 00:10）+ 优惠券过期状态刷新（每小时） |

### 3. cloudmall-web 前端（Element Plus + ECharts）
- 买家端：购物车 `/cart`、结算 `/checkout`、我的订单 `/orders`（支付/取消/收货/详情）、优惠券中心 `/coupons`；
- 管理端：订单管理 `/admin/orders`（筛选/详情/发货）、优惠券管理 `/admin/coupons`（CRUD/停用/领取记录）、数据看板 `/admin/dashboard`（4 卡片 + 折线趋势 + 状态饼图 + 订单量柱图 + 销量 Top10）；
- 跨成员补充：`LoginView.vue` 由占位改为真实登录（`POST /api/user/auth/login` + token 存储 + 管理员跳转），演示必需。

## 二、关键实现要点（评分点）

1. **跨服务调用全部走 Feign 合同**：`cloudmall-common` 中的 `OrderClient` / `OperationClient` / `ProductClient` / `UserClient` 与 `FEIGN_CONTRACT.md` 完全一致，未私改签名；Feign 调用统一携带 `X-User-Id`，内部接口路径统一 `/internal/**` 且被网关拦截外部访问。
2. **金额与并发安全**：`BigDecimal` 计算，优惠券核销/库存扣减放在同一事务；下单失败回滚库存与优惠券；取消/超时关单同样回滚并回补库存。
3. **订单状态机**：0 待支付 → 1 已支付待发货 → 2 已发货 → 3 已完成；0 → 4 已取消（用户取消/超时关闭），非法流转抛 `BusinessException`。
4. **降级**：商品/用户/运营服务不可用时，看板与统计聚合降级为空数据/0，不阻塞主流程（日志 WARN）。
5. **鉴权**：买家接口从 `UserContext.getUserId()` 取当前用户；管理端统一 `@RequireAdmin`；`@OperationLog` 记录管理端操作。

## 三、测试与验证

- 单元测试：`cloudmall-order` 25 个、`cloudmall-operation` 11 个全部通过（`mvn -o test -pl cloudmall-order,cloudmall-operation`）。
- 接口联调（经网关 8080 + 真实 JWT）：
  - 登录 → 地址 → 商品 → 加购 → 预览 → 领券 → 下单（¥756 优惠 ¥60 实付 ¥696）→ 支付 → 管理员发货 → 确认收货，全链路通过；
  - 后台：订单分页/状态分布/领券记录/看板统计（订单量、销售额、新增用户）与订单库一致；`/api/operation/admin/stats/aggregate` 手动聚合成功。
- 页面验证：Chrome/Edge 打开 `http://127.0.0.1:5173`，admin/123456 登录后看板 4 图 4 卡渲染真实数据、订单管理发货/详情、优惠券领券记录弹窗均正常；alice/123456 完成加购→结算→提交订单→模拟支付→我的订单状态变为“已支付待发货”。

## 四、本地运行（本机已按原生服务方式起好，未用 Docker）

| 服务 | 端口 | 启动方式 |
| --- | --- | --- |
| MySQL 8.0 | 3306 | `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe`（root/123456，已建 4 库 11 表） |
| Nacos | 8848/9848 | `D:\期末项目\.infra\nacos\nacos\bin\startup.cmd -m standalone` |
| gateway | 8080 | `java -jar cloudmall-gateway/target/*.jar` |
| user / product | 8081 / 8082 | 同上（`-DMYSQL_PORT=3306 -DMYSQL_PASSWORD=123456` 等） |
| order / operation | 8083 / 8084 | 同上；日志在 `.infra/*.log` |
| 前端 | 5173 | `cd cloudmall-web && npm run dev`（`npm run build` 产物在 `dist/`） |

> 说明：`deploy/docker-compose-infra.yml` 需要 Docker Desktop + WSL2，本机暂未启用（需重启并安装 WSL2 内核），因此改用原生 MySQL/Nacos 运行；禅道（8090）本次未部署，缺陷管理留待环境支持后补录。

## 五、与实训方案/合同的偏差与待办

- `FEIGN_CONTRACT.md` 中未明确的点（订单状态分布数据来源、优惠券过期状态触发方式、发货请求字段、优惠券折扣上限、`t_daily_stats` 历史数据）已按下述默认实现：状态分布由订单服务实时统计；过期状态由运营域定时刷新（status=2）；发货用 `StockOperateRequest` 同构字段；折扣不超过券面额；统计表按天聚合，历史数据由 Quartz 每日补算。
- 成员A 的首页/商品列表/注册页仍为占位页（`HomeView.vue` 等），买家从“加购”入口进入购物车前需商品页接入；本成员已补充可用的登录页以便演示。
- 演示数据：本地库保留 1 笔“已完成”订单（用满减券）与 1 笔“已支付待发货”订单，可直接用于截图。
- 仓库根目录的 `微服务架构系统开发综合实训_学生项目设计报告模板.docx` 为报告模板，未纳入版本库。
