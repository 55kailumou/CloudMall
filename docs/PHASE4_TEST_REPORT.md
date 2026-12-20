# CloudMall 阶段四实机联调、负载均衡、安全与并发压测报告

> 测试时间：2026-12-20（Asia/Tokyo +09:00）
> 执行分支：`dev`（基于提交 `05728c8`）
> 部署方式：Docker Compose 全栈 10 容器化编排（`deploy/docker-compose-infra.yml` + `deploy/docker-compose-app.yml --profile lb`）

---

## 1. 全栈容器化运行状态（10 / 10 容器正常运行）

```text
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml --profile lb up -d --build
```

| 容器名 | 运行状态 | 端口映射 | 说明 |
| --- | --- | --- | --- |
| `cloudmall-mysql` | Up (healthy) | `3307:3306` | MySQL 8.0（4 库 11 表 + UTF-8 中文种子数据） |
| `cloudmall-nacos` | Up | `8848:8848`, `9848:9848` | Nacos 2.3.2 注册中心（单机模式） |
| `cloudmall-zentao` | Up | `8090:80` | 禅道开源版（内置独立 MySQL） |
| `cloudmall-gateway` | Up | `8080:8080` | Spring Cloud Gateway + JWT 全局鉴权 + Knife4j 聚合 |
| `cloudmall-user` | Up | `8081:8081` | 用户、认证、地址簿与客服工单微服务 |
| `cloudmall-product` | Up | `8082:8082` | 商品目录与库存微服务（实例 1） |
| `cloudmall-product-2` | Up | `8092:8092` | 商品目录与库存微服务（实例 2，`--profile lb`） |
| `cloudmall-order` | Up | `8083:8083` | 购物车、订单状态机与 Quartz 超时关单微服务 |
| `cloudmall-operation` | Up | `8084:8084` | 优惠券、每日经营统计与 Quartz 汇总微服务 |
| `cloudmall-web` | Up | `8088:80` | Vue 3 + Vite 多阶段构建 + Nginx 反向代理 |

### Nacos 注册中心服务健康核验（6 个健康实例全部就绪）

| 服务名 | 健康实例数 / 期望数 | 注册端口 |
| --- | :---: | --- |
| `cloudmall-gateway` | 1 / 1 | `8080` |
| `cloudmall-user` | 1 / 1 | `8081` |
| `cloudmall-product` | **2 / 2** | **`8092, 8082`** |
| `cloudmall-order` | 1 / 1 | `8083` |
| `cloudmall-operation` | 1 / 1 | `8084` |

---

## 2. 双实例负载均衡与网关 API 安全验证（15 / 15 全部通过）

执行命令：
```powershell
powershell -ExecutionPolicy Bypass -File testing/scripts/verify-loadbalancer-and-api.ps1
```

### 2.1 负载均衡命中分布（`GET /api/product/ping`，共 12 次）

| 实例端口 | 命中次数 | 占比 |
| --- | ---: | ---: |
| `8082` | 6 | 50% |
| `8092` | 6 | 50% |

> 结论：Gateway `lb://cloudmall-product` 严格按 1:1 轮询将请求均衡分发至双容器实例。

### 2.2 接口功能、异常码与安全隔离汇总表

| 检查项 | 接口路径 | 预期结果 | 实际 HTTP | 实际业务码 | 状态 | 备注 |
| --- | --- | --- | :---: | :---: | :---: | --- |
| Nacos 双实例健康检查 | `GET /nacos/v1/ns/instance/list?serviceName=cloudmall-product` | HTTP 200, 健康端口含 8082/8092 | 200 | - | PASS | 健康实例数=2, 端口=[8082, 8092] |
| 网关轮询探活 (12次) | `GET /api/product/ping` | HTTP 200, 命中全部端口 8082/8092 | 200 | 200 | PASS | 端口命中分布: 8082:6, 8092:6 |
| 公开查询商品分类 | `GET /api/product/categories` | HTTP 200 / code 200 | 200 | 200 | PASS |  |
| 公开分页检索商品 | `GET /api/product/products?pageNum=1&pageSize=12&sort=sales` | HTTP 200 / code 200 | 200 | 200 | PASS |  |
| 买家登录 (alice) | `POST /api/user/auth/login` | HTTP 200 / code 200 | 200 | 200 | PASS | 获取 userToken |
| 管理员登录 (admin) | `POST /api/user/auth/login` | HTTP 200 / code 200 | 200 | 200 | PASS | 获取 adminToken |
| 已登录查询个人资料 | `GET /api/user/profile` | HTTP 200 / code 200 | 200 | 200 | PASS |  |
| 管理员查询用户列表 | `GET /api/user/admin/users` | HTTP 200 / code 200 | 200 | 200 | PASS |  |
| 错误密码登录校验 | `POST /api/user/auth/login` | HTTP 200 / code 1002 | 200 | 1002 | PASS | GlobalExceptionHandler 封装业务码 |
| 未登录访问受保护接口 | `GET /api/user/profile` | HTTP 401 / code 401 | 401 | 401 | PASS | 网关 JWT 过滤器拦截 |
| 买家越权访问后台接口 | `GET /api/user/admin/users (buyer)` | HTTP 403 / code 403 | 403 | 403 | PASS | 网关角色权限校验拦截 |
| 内部接口隔离(直连路径) | `POST /internal/product/batch` | HTTP 403/404 (网关阻断) | 404 | - | PASS | 未暴露外部路由，禁止外部经网关访问 `/internal/**` |
| 内部接口隔离(服务前缀) | `POST /api/product/internal/product/batch` | HTTP 403 / code 403 | 403 | 403 | PASS | JwtAuthGlobalFilter 拦截含 `/internal/` 请求 |
| 非法注册参数校验 | `POST /api/user/auth/register` | HTTP 200 / code 400 | 200 | 400 | PASS | ErrorCode.BAD_REQUEST |
| 不存在商品详情查询 | `GET /api/product/products/999999` | HTTP 200 / code 2001 | 200 | 2001 | PASS | ErrorCode.PRODUCT_NOT_FOUND |

---

## 3. Nginx 前端、反向代理、Knife4j 与跨服务 Feign 聚合实测

| 验证项 | URL | 实际结果 |
| --- | --- | --- |
| Nginx 托管前端首页 | `GET http://localhost:8088/` | HTTP `200`（962 字节 HTML） |
| Nginx `/api/` 反代 + 中文编码 | `GET http://localhost:8088/api/product/categories` | HTTP `200`，`code=200`，返回 `数码外设 / 办公家居 / 潮流服饰 / 精选图书`（UTF-8 无乱码） |
| Knife4j 聚合接口文档 | `GET http://localhost:8080/doc.html` | HTTP `200`（1,903 字节） |
| 个人中心跨服务 Feign 实时聚合 | `GET http://localhost:8080/api/user/profile/overview`（alice JWT） | HTTP `200`，`degraded: false`，`addressCount: 2, openTicketCount: 0, toReceiveOrderCount: 1, totalOrderCount: 1, availableCouponCount: 1` |

> `degraded: false` 证明 `cloudmall-user` → `cloudmall-order` / `cloudmall-operation` 的容器内 OpenFeign 跨服务调用已完全打通（无降级）。

---

## 4. 高并发性能压测与防超卖验证

执行环境说明：本机未预装 `jmeter` CLI，脚本自动回退使用 **.NET `RunspacePool` + `HttpClient`（`ManualResetEventSlim` 并发集合点屏障）** 进行真实多线程 HTTP 压测（同套测试亦提供 JMeter 5.6.3 `.jmx` 文件位于 `testing/jmeter/`）。

### 4.1 50 与 100 并发商品查询压测（通过网关双实例轮询）

执行命令：
```powershell
powershell -ExecutionPolicy Bypass -Command "& 'testing/scripts/run-stress-test.ps1' -Mode all -Threads 50,100 -Loops 20 -ProductId 1"
```

| Threads | Endpoint | Total | Success | Error% | Avg(ms) | P95(ms) | P99(ms) | TPS |
| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 50 | `GET /api/product/products` | 1000 | 1000 | 0.00% | 56.90 | 114.47 | 151.12 | 404.23 |
| 50 | `GET /api/product/categories` | 1000 | 1000 | 0.00% | 42.78 | 87.22 | 110.63 | 404.23 |
| **50** | **TOTAL** | **2000** | **2000** | **0.00%** | **49.84** | **103.83** | **136.96** | **808.47** |
| 100 | `GET /api/product/products` | 2000 | 2000 | 0.00% | 72.36 | 137.53 | 177.94 | 609.64 |
| 100 | `GET /api/product/categories` | 2000 | 2000 | 0.00% | 55.15 | 109.43 | 141.97 | 609.64 |
| **100** | **TOTAL** | **4000** | **4000** | **0.00%** | **63.76** | **125.38** | **167.57** | **1219.28** |

> 结论：100 并发下 4,000 次请求 **错误率 0.00%**，网关双实例吞吐量达到 **1,219.28 TPS**，平均耗时仅 **63.76 ms**。

### 4.2 高并发库存扣减防超卖验证（目标商品 ID=1：`CloudKey 87键热插拔机械键盘`，初始库存 100、初始销量 42）

#### 场景 A：100 线程等量争抢（`threads=100`）

| 指标 | 数值 |
| --- | ---: |
| 初始库存 (`initialStock`) | 100 |
| 并发线程数 (`threads`) | 100 |
| 预期成功扣减次数 | 100 |
| 实际成功 (`code=200`) | 100 |
| 库存不足拒绝 (`code=2003`) | 0 |
| 异常 / 500 错误数 | 0 |
| 扣减后剩余库存 | 0 |
| 销量变化 | 42 → 142 |
| 防超卖校验结果 | **PASS** |
| 自动回滚恢复 | `100/100` 成功（0 失败），已恢复 `stock=100, sales=42` |

#### 场景 B：120 线程超量争抢（`threads=120 > initialStock=100`）

执行命令：
```powershell
powershell -ExecutionPolicy Bypass -Command "& 'testing/scripts/run-stress-test.ps1' -Mode oversell -Threads 120 -ProductId 1"
```

| 指标 | 数值 |
| --- | ---: |
| 初始库存 (`initialStock`) | 100 |
| 并发线程数 (`threads`) | 120 |
| 预期成功扣减次数 | 100 |
| 实际成功 (`code=200`) | **100** |
| 库存不足精准拒绝 (`code=2003`) | **20** |
| 异常 / 500 错误数 | **0** |
| 扣减后剩余库存 | **0**（未出现负库存） |
| 销量变化 | 42 → 142 |
| 吞吐 / 延迟 | `8.76 TPS`，Avg `8256.99 ms`，P95 `13682.92 ms`，P99 `13693.73 ms`（单行热锁串行排队保护） |
| 防超卖校验结果 | **PASS（零超卖）** |
| 自动回滚恢复 | `100/100` 成功（0 失败），已恢复 `stock=100, sales=42` |

> 结论：依靠 `ProductMapper.xml` 原子条件更新 `WHERE id = #{productId} AND status = 1 AND stock >= #{quantity}`，在 120 线程同时涌入时精准放行 100 笔、拒绝 20 笔（返回 `2003` 库存不足），**0 超卖、0 负库存、0 系统 500 错误**。

---

## 5. 实机验证中发现并修复的脚本与工程细节

1. **补充 `.dockerignore` 与 `cloudmall-web/.dockerignore`**：构建前拦截 `node_modules/`、`.git/` 与源码目录进入上下文，避免 `cloudmall-web/Dockerfile` 的 `COPY . .` 将 Windows `node_modules` 覆盖容器内 Linux 依赖，并大幅缩小后端镜像构建上下文。
2. **修复 `verify-loadbalancer-and-api.ps1` 的 3 处 PowerShell 5.1 兼容性细节**：
   - `[string]$Body = $null` 会被 PowerShell 5.1 强制转为空字符串 `""`，导致 GET 请求报错 `Cannot send a content-body with this verb-type.` → 改为 `-not [string]::IsNullOrEmpty($Body)`。
   - HTTP 401/403 异常响应体在 PowerShell 5.1 中需优先读取 `$_.ErrorDetails.Message`（否则 `GetResponseStream()` 已被框架消耗为空）。
   - `POST /internal/product/batch` 因网关未配置对应外部路由直接返回 HTTP `404` 阻断，而 `POST /api/product/internal/product/batch` 被 `JwtAuthGlobalFilter` 拦截返回 HTTP `403 / code 403`，两者均验证内部接口外部不可达。
3. **PowerShell `-File` 数组参数传参注意点**：使用 `-File` 传递 `-Threads 50,100` 时会被当作单个字符串导致 `[int[]]` 解析为 `50100`，改用 `-Command "& '...' -Threads 50,100"` 即可正确传入数组 `[50, 100]`。

---

## 6. 常用访问入口（当前容器均保持运行）

- **前端商城（Nginx 容器）**：`http://localhost:8088`
- **Knife4j 聚合接口文档**：`http://localhost:8080/doc.html`
- **Nacos 控制台**：`http://localhost:8848/nacos`
- **禅道项目管理**：`http://localhost:8090`
- **演示账号（密码均为 `123456`）**：`admin`（管理员）、`alice` / `bob`（买家）
