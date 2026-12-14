# CloudMall 跨服务 OpenFeign 契约与联调约定

## 1. 服务端口与独立数据库映射

| 服务名 | 端口 | 负责人 | 独立 Schema | 网关路由前缀 |
| :--- | :--- | :--- | :--- | :--- |
| `cloudmall-gateway` | `8080` | 共同底座 | — | 统一入口（Knife4j 聚合：`http://localhost:8080/doc.html`） |
| `cloudmall-user` | `8081` | 成员 A | `cloudmall_user` | `/api/user/**` |
| `cloudmall-product` | `8082`（双实例 `8092`） | 成员 A | `cloudmall_product` | `/api/product/**` |
| `cloudmall-order` | `8083` | 成员 B | `cloudmall_order` | `/api/order/**` |
| `cloudmall-operation` | `8084` | 成员 B | `cloudmall_operation` | `/api/operation/**` |

## 2. 本地基础设施访问地址（`deploy/docker-compose-infra.yml`）

- **MySQL 8.0**：`localhost:3307`（避开本机 3306 冲突），账号 `root` / `root`，首次启动自动执行 `deploy/init-sql/` 建 4 库 11 表及种子数据。
- **Nacos 2.3.2**：`http://localhost:8848/nacos`（同时开放 gRPC 端口 `9848`）。
- **禅道开源版**：`http://localhost:8090`（内置独立 MySQL，用于需求/任务/用例与缺陷闭环）。
- **种子测试账号**（密码统一为 `123456`）：
  - `admin`（`ADMIN` 管理员）
  - `alice`（`USER` 买家）
  - `bob`（`USER` 买家）

---

## 3. 统一公共约定

1. **内部路径隔离**：所有仅供 OpenFeign 内部调用的接口统一使用 `/internal/**` 前缀。网关已配置拒绝包含 `/internal/` 的外部请求（返回 HTTP `403`）。
2. **共享 DTO 位置**：所有跨服务 DTO 统一放在 `cloudmall-common` 的 `com.cloudmall.common.dto.internal` 包下，双方禁止各自复制定义。
3. **用户信息透传**：
   - 前端请求经网关校验 JWT 后，网关自动剥离伪造头并注入 `X-User-Id`、`X-Username`、`X-User-Role`，下游通过 `UserContext.getUserId()` 获取。
   - 跨服务 Feign 调用（含 Quartz 定时任务）优先通过方法参数或路径显式传递 `userId`。

---

## 4. `/internal/**` 跨服务 Feign 接口契约

### A. `cloudmall-user` 提供的内部接口（成员 A 实现）

| 方法与路径 | 请求参数 / Body | 响应结构 | 调用方与用途 |
| :--- | :--- | :--- | :--- |
| `GET /internal/user/address/{addressId}` | `@RequestParam("userId") Long userId` | `Result<AddressSnapshotDTO>` | `order` 下单校验地址归属并保存快照 |
| `POST /internal/user/batch-simple` | `@RequestBody List<Long> userIds` | `Result<Map<Long, UserSimpleDTO>>` | `product` 回显操作人昵称；`order`/`operation` 查用户 |
| `GET /internal/user/stats/daily-new` | `@RequestParam("date") String date` (`yyyy-MM-dd`) | `Result<DailyUserStatsDTO>` | `operation` 每日汇总新增用户与用户总数 |

### B. `cloudmall-product` 提供的内部接口（成员 A 实现）

| 方法与路径 | 请求参数 / Body | 响应结构 | 调用方与用途 |
| :--- | :--- | :--- | :--- |
| `POST /internal/product/batch` | `@RequestBody List<Long> productIds` | `Result<List<ProductSimpleDTO>>` | `order` 购物车/下单批量校验商品信息与上架状态 |
| `POST /internal/product/stock/deduct` | `@RequestBody StockOperateRequest` | `Result<Void>` | `order` 下单原子扣减库存（SQL 条件更新防超卖，整批事务回滚） |
| `POST /internal/product/stock/rollback` | `@RequestBody StockOperateRequest` | `Result<Void>` | `order` 下单异常补偿 / 用户取消 / Quartz 超时关单回滚库存 |
| `GET /internal/product/stats/top` | `@RequestParam(defaultValue="5") Integer limit` | `Result<List<ProductSimpleDTO>>` | `operation` ECharts 热门商品 Top5 |
| `GET /internal/product/stats/category-sales` | — | `Result<List<CategorySalesDTO>>` | `operation` ECharts 分类销量饼图 |

### C. `cloudmall-order` 提供的内部接口（成员 B 实现）

| 方法与路径 | 请求参数 / Body | 响应结构 | 调用方与用途 |
| :--- | :--- | :--- | :--- |
| `GET /internal/order/user-overview` | `@RequestParam("userId") Long userId` | `Result<UserOrderOverviewDTO>` | `user` 个人中心聚合待支付/待收货订单数（下游不可用时降级返回 0） |
| `GET /internal/order/check-owner` | `@RequestParam("orderNo") String orderNo, @RequestParam("userId") Long userId` | `Result<Boolean>` | `user` 提交售后工单关联订单时校验订单归属 |
| `GET /internal/order/stats/daily` | `@RequestParam("date") String date` | `Result<Map<String, Object>>` | `operation` Quartz 汇总当日订单数、销售额与取消数 |

### D. `cloudmall-operation` 提供的内部接口（成员 B 实现）

| 方法与路径 | 请求参数 / Body | 响应结构 | 调用方与用途 |
| :--- | :--- | :--- | :--- |
| `GET /internal/operation/coupon/user-overview` | `@RequestParam("userId") Long userId` | `Result<UserCouponOverviewDTO>` | `user` 个人中心聚合可用优惠券数（下游不可用时降级返回 0） |
| `POST /internal/operation/coupon/use` | `@RequestParam("recordId") Long recordId, @RequestParam("userId") Long userId, @RequestParam("orderNo") String orderNo, @RequestParam("orderAmount") BigDecimal orderAmount` | `Result<BigDecimal>`（返回抵扣金额） | `order` 下单校验满减门槛并核销优惠券 |
| `POST /internal/operation/coupon/refund` | `@RequestParam("recordId") Long recordId, @RequestParam("orderNo") String orderNo` | `Result<Void>` | `order` 异常补偿 / 取消 / 超时关单返还优惠券 |

---

## 5. 异常补偿与容错降级约定

- **写链路补偿（`cloudmall-order`）**：下单依次执行 `校验地址 -> 扣减库存 -> 核销优惠券 -> 创建订单`。若后续步骤抛异常，必须捕获并显式调用 `/internal/product/stock/rollback` 与 `/internal/operation/coupon/refund`。
- **读聚合降级（`cloudmall-user` / `cloudmall-product`）**：`user` 个人中心聚合 `order`/`operation` 概览数据时，捕获 `FeignException` / 运行时异常并记录 `warn` 日志，降级返回 `0`，保证登录与个人中心核心功能不受下游未启动影响。
