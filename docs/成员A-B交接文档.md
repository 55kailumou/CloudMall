# 成员A ↔ 成员B 交接文档

> 交接时间：2026-12-14 ｜ 交接人：成员B（订单域 + 运营域）｜ 接收人：成员A（用户域 + 商品域）
> 仓库：`https://github.com/55kailumou/CloudMall` ｜ 集成分支：`dev`（当前 `1d79f92`）

---

## 0. 一句话摘要

**成员B的订单域、运营域（后端 + 前端买家 4 页 + 后台 3 页）已全部完成、测试通过、已合入 `dev` 并推送。**
成员A剩下要做的是**前台商品/首页/注册/个人中心/工单页面**和**后台用户/分类/商品/工单页面**，以及对应的 `api/product.js`、`api/user.js` 两个前端 api 文件；后端接口 A 侧已实现完毕，B 侧已按其契约调用并验证联调通过，**不需要改任何 Feign 签名**。

---

## 1. 仓库现状与拉代码

```bash
git fetch origin
git checkout dev && git pull origin dev        # 拿到最新集成代码（1d79f92）
# 如果你在自己的 feat/memberA-* 分支上继续开发：
git checkout feat/memberA-xxx
git merge dev                                   # 解决冲突后再继续
```

| 分支 | 最新提交 | 内容 |
| --- | --- | --- |
| `dev` | `1d79f92` | 全量集成：公共底座 + 网关/鉴权 + A 的 user/product + B 的 order/operation + 前端页面 + 交付文档 |
| `feat/memberA-user` | `3be8fbe`（远端） | A 的用户域后端 |
| `feat/memberA-product` | 远端同名 | A 的商品域后端 |
| `feat/memberB-order` | `3136556` | B 订单域 + 前端联调修正 |
| `feat/memberB-operation` | `6025d1f` | B 运营域 |

> 注意：`dev` 已经包含 A 的 user/product 服务代码（合并提交 `eb745e2`），所以 A 直接在 `dev` 上拉代码即可联调，不必等自己分支合并。

- 本机运行时：MySQL `3306`（root/123456，原生安装，**不是** compose 里的 3307）、Nacos `8848`、网关 `8080`、user `8081`、product `8082`、order `8083`、operation `8084`、前端 `5173`（vite 已配 `/api → 8080` 代理）。
- 接口文档聚合：`http://localhost:8080/doc.html`（Knife4j，已配好，各服务菜单可切换）。

---

## 2. 成员B已完成、A 不需要重做的部分

**后端**
- `cloudmall-order`：购物车、下单（金额快照/库存扣减/券核销）、支付、取消、确认收货、Quartz 超时关单、管理端订单（分页/状态分布/发货）、4 个内部接口。
- `cloudmall-operation`：优惠券（领取/我的/核销/返还/过期刷新）、每日经营统计（看板/近7天/销量Top/分类销量/聚合）、管理端优惠券（CRUD/停用/领取记录）、4 个内部接口、2 个 Quartz 任务。

**前端**
- 买家：`/cart`、`/checkout`、`/orders`、`/coupons` + `components/BuyerNav.vue`（导航/购物车角标/退出登录）。
- 后台：`/admin/dashboard`（4 卡 4 图）、`/admin/orders`、`/admin/coupons`；`AdminLayout.vue` 已带 3 个菜单项。
- **`LoginView.vue` 原本是"待接入"占位，B 已改为真实登录**（`POST /api/user/auth/login` → `userStore.setAuth(token, user)`，管理员跳 `/admin/dashboard`，支持 `?redirect=`）。A 只需补注册页，登录页可直接复用或按需美化。

---

## 3. 成员A还需要做的工作清单

### 3.1 前台页面（对应评分点：商品浏览、注册、个人中心、客服工单）
| 路由 | 页面 | 依赖接口 |
| --- | --- | --- |
| `/`（改造 `HomeView.vue`） | 首页：分类导航 + 分页搜索 + 排序 + 商品卡片 | `GET /product/categories`、`GET /product/products` |
| `/product/:id`（新增） | 商品详情 + **加入购物车**按钮 | `GET /product/products/{id}`、`POST /order/cart` |
| `/register`（新增） | 买家注册 | `POST /user/auth/register` |
| `/profile`（新增） | 个人中心/资料修改/概览（订单数、优惠券数） | `GET/PUT /user/profile`、`GET /user/profile/overview` |
| `/tickets`（新增） | 我的工单列表 + 提交工单 + 关闭 | `GET/POST /user/tickets`、`PUT /user/tickets/{id}/close` |

### 3.2 后台页面（加到 `AdminLayout.vue` 预留菜单注释处 + `router/index.js` 预留注释处）
- `/admin/users` 用户管理（`GET /user/admin/users`、`PUT /user/admin/users/{id}/status`）
- `/admin/categories` 分类管理（`GET/POST/PUT/DELETE /product/admin/categories...`）
- `/admin/products` 商品管理（`GET /product/admin/products`、新增/编辑/上下架/删除）
- `/admin/tickets` 工单管理（`GET /user/admin/tickets`、受理/解决/归档）

### 3.3 前端 api 层（当前只有 `api/order.js`、`api/operation.js`）
新建 `src/api/product.js`、`src/api/user.js`，统一用 `@/utils/request`（`baseURL=/api`，自动带 token，`code!==200` 自动弹错）。参考骨架：

```js
// src/api/product.js
import request from '@/utils/request'
export const productApi = {
  categories: () => request.get('/product/categories'),
  page: (params) => request.get('/product/products', { params }),
  detail: (id) => request.get(`/product/products/${id}`)
}
export const adminProductApi = {
  page: (params) => request.get('/product/admin/products', { params }),
  create: (data) => request.post('/product/admin/products', data),
  update: (id, data) => request.put(`/product/admin/products/${id}`, data),
  updateStatus: (id, status) => request.put(`/product/admin/products/${id}/status`, null, { params: { status } }),
  remove: (id) => request.delete(`/product/admin/products/${id}`)
}

// src/api/user.js
import request from '@/utils/request'
export const authApi = {
  register: (data) => request.post('/user/auth/register', data),
  login: (data) => request.post('/user/auth/login', data)
}
export const addressApi = {
  list: () => request.get('/user/addresses'),
  create: (data) => request.post('/user/addresses', data),
  update: (id, data) => request.put(`/user/addresses/${id}`, data),
  setDefault: (id) => request.put(`/user/addresses/${id}/default`),
  remove: (id) => request.delete(`/user/addresses/${id}`)
}
```

### 3.4 商品卡片上的"加入购物车"按钮（B 的 `POST /api/order/cart` 已就绪）

```js
import { cartApi } from '@/api/order'   // 已在 api/order.js 中
await cartApi.add({ productId: product.id, quantity: 1 })
// 成功后可调用 BuyerNav 暴露的 loadCartCount() 刷新角标
```

---

## 4. 接口契约（务必保持不变）

### 4.1 A 的服务必须继续提供的内部接口（B 的 order/operation 已在调用，联调已通过）

| 提供方 | 方法 路径 | 入参 | 返回 `data` | 调用方 |
| --- | --- | --- | --- | --- |
| product | `POST /internal/product/batch` | `List<Long>` productIds | `List<ProductSimpleDTO>{id,categoryId,categoryName,name,price,stock,sales,imageUrl,status}` | order |
| product | `POST /internal/product/stock/deduct` | `StockOperateRequest{orderNo, items:[{productId,quantity}]}` | `null` | order（下单扣库存） |
| product | `POST /internal/product/stock/rollback` | 同上 | `null` | order（取消/超时回滚） |
| product | `GET /internal/product/stats/top?limit=5` | limit | `List<ProductSimpleDTO>` | operation（看板销量Top10） |
| product | `GET /internal/product/stats/category-sales` | — | `List<CategorySalesDTO>{categoryId,categoryName,salesCount}` | operation（分类销量） |
| user | `GET /internal/user/address/{addressId}?userId=` | addressId, userId | `AddressSnapshotDTO{id,userId,receiverName,receiverPhone,provinceCityArea,detailAddress}` | order（下单取地址快照） |
| user | `GET /internal/user/stats/daily-new?date=yyyy-MM-dd` | date | `DailyUserStatsDTO{statDate,newUserCount,totalUserCount}` | operation（看板新增用户） |

> 这些路径/字段都在 `cloudmall-common/src/main/java/com/cloudmall/common/dto/internal/` 里，**B 侧 Feign 客户端按此调用**；A 侧实现已存在（`InternalProductController`、`InternalUserController`），只要不动签名就不会破坏 B。

### 4.2 B 提供给 A 的内部接口（A 的 `cloudmall-user` 已在调用；其他 A 页面也可复用）

| 方法 路径 | 说明 | 返回 |
| --- | --- | --- |
| `GET /internal/order/user-overview?userId=` | 用户概览：订单数/消费额等（A 的个人中心 overview 已用） | `UserOrderOverviewDTO` |
| `GET /internal/order/check-owner?orderNo=&userId=` | 校验订单归属（A 侧鉴权用） | `Boolean` |
| `GET /internal/order/stats/daily?date=yyyy-MM-dd` | 某日订单量/销售额/取消数 | `Map<String,Object>` |
| `GET /internal/operation/coupon/user-overview?userId=` | 用户优惠券概览（A 的个人中心已用） | `UserCouponOverviewDTO` |

### 4.3 前台（经网关）接口速查——A 的页面直接使用

```text
GET  /api/product/categories
     → Result<List<CategoryVO{id,name,parentId,sortOrder,status}>>

GET  /api/product/products?pageNum=1&pageSize=10&categoryId=&keyword=&minPrice=&maxPrice=&sort=default|sales|price_asc|price_desc
     → Result<PageResult{total,pageNum,pageSize,records:[ProductVO{id,categoryId,categoryName,name,subtitle,price,stock,sales,imageUrl,status,statusDesc,description,createTime,updateTime}]}>

GET  /api/product/products/{id}
     → Result<ProductVO>          // 未上架/不存在返回 404 业务码

POST /api/order/cart             // 加购（需登录）
     body { "productId": 8, "quantity": 1 }

POST /api/user/auth/register     // 注册（白名单免登录）
     body { "username":"tom","password":"123456","nickname":"汤姆","phone":"13800138002" }
     → Result<UserVO{id,username,nickname,phone(脱敏),role,status,createTime}>

POST /api/user/auth/login        // 登录（白名单免登录）
     body { "username":"alice","password":"123456" }
     → Result<LoginVO{token, user:UserVO}>

GET  /api/user/addresses         // 地址列表（结算页 B 已用）
GET/PUT /api/user/profile 、GET /api/user/profile/overview
GET/POST /api/user/tickets 、PUT /api/user/tickets/{id}/close
```

### 4.4 统一约定
- 响应统一 `Result{code,message,data,timestamp}`，`code=200` 成功；分页统一 `PageResult`，列表字段是 **`records`**（不是 list），分页参数 `pageNum/pageSize`。
- 错误码：HTTP 401 未登录 / 403 无权限（含非管理员访问 `/admin/`）/ 400 参数错误；业务错误码见 `cloudmall-common/.../exception/ErrorCode.java`。
- 时间：JSON 为 ISO 格式 `2026-12-14T16:10:07`；`LocalDate` 参数用 `yyyy-MM-dd`。
- 金额统一 `BigDecimal`，不要用 double。

---

## 5. 前端集成约定与共享文件冲突风险

**可以直接复用的东西**
- `src/utils/request.js`：`baseURL=/api`，请求自动带 `Authorization: Bearer <token>`，`code!==200` 自动 `ElMessage.error`，401 自动登出跳 `/login`。
- `src/stores/user.js`：`userStore.setAuth(token, user)` / `logout()` / `isLoggedIn` / `isAdmin`（判断 `userInfo.role === 'ADMIN'`），token 存 localStorage 键 `cloudmall_token`。
- `src/components/BuyerNav.vue`：任何买家页面顶部引入 `<BuyerNav />` 即可，自带购物车角标（`cartApi.count()`）与登录态下拉菜单。
- 页面骨架可参考 B 的 `CartView.vue`/`OrdersView.vue`/`AdminCouponsView.vue`（Element Plus + 分页 + 弹窗写法一致）。

**A 改这些文件时注意（都是 B 也已改过的共享文件）**
| 文件 | B 已做的改动 | A 注意 |
| --- | --- | --- |
| `src/router/index.js` | 新增 `/cart /checkout /orders /coupons`、`/admin/*`；第 24 行、第 52 行有"成员A路由预留"注释 | 在预留注释处**追加**路由，勿删除 B 的路由 |
| `src/views/AdminLayout.vue` | 左侧菜单 3 项、第 24 行有"成员A后台菜单预留" | 追加 用户/分类/商品/工单 菜单项 |
| `src/views/LoginView.vue` | B 已改为真实登录（含账号提示、回车登录、redirect 支持） | 一般不用动；如要重写，保留 `userStore.setAuth` 与管理员跳转逻辑 |
| `src/App.vue` | 只有 `<router-view />` | 可自行加全局布局，注意别包裹重复的 BuyerNav |
| `cloudmall-web/vite.config.js` | 已配 `/api` → `http://localhost:8080` | 不要改成直连 8081/8082 |
| `LoginView` 相关跳转 | 登录成功：管理员→`/admin/dashboard`，买家→`/` 或 `?redirect=` | 注册成功后建议直接登录并跳转 |

---

## 6. 联调容易踩的坑（B 已经踩过，A 可避坑）

1. **网关统一入口 `:8080`**：前端只访问 `/api/**`，不要直连 8081/8082/8083/8084；`/internal/**` 从外部访问一律 403（网关强制拦截）。
2. **鉴权头由网关注入**：客户端不要自己传 `X-User-Id`（会被网关清除）；需要当前用户时后端用 `UserContext.getUserId()`。
3. **白名单**：只有 `POST /api/user/auth/login|register` 和 `GET /api/product/categories/**`、`GET /api/product/products/**`、各服务 `/ping` 免登录；其余接口必须带 token。
4. **管理员路由**：路径里含 `/admin/` 时网关强制校验 JWT 里 `role=ADMIN`，A 的后台接口已加 `@RequireAdmin`，前端只需保证用 admin 账号登录。
5. **库存语义**：order 下单前调 `stock/deduct`，失败回滚；A 的商品下架后详情接口返回 404，前端商品卡片要处理空态/下架提示。
6. **数组参数序列化**：前端传数组（如结算页 `cartItemIds=4,3`）时，B 的 `api/order.js` 已用 `paramsSerializer: { indexes: null }`；A 若传数组参数注意同样处理。
7. **前端字段名要与后端 VO 一致**：B 出现过 `orderNo → keyword`、`records` 漏 `couponId` 的字段不一致问题，A 开发时以 Swagger `/doc.html` 的 schema 为准。
8. **端口/环境**：本机是原生 MySQL `3306`（不是 compose 的 3307），Nacos `8848`；Docker 版 compose 尚未启用（需要重启装 WSL2），禅道 8090 暂未部署。
9. **重新打包**：正在运行的 order/operation 会锁住 jar，`mvn package` 前先停服务，否则报 `Unable to rename ...jar.original`。

---

## 7. 建议的联调步骤（A 拿到后照着跑，约 30 分钟）

1. `git fetch && git checkout dev && git pull`；起 MySQL/Nacos/5 个服务/前端（命令见 `docs/成员B交付说明.md` 第四节）。
2. 浏览器打开 `http://localhost:5173`，`admin/123456` 登录 → 后台可见 B 的看板（数据取自真实统计）。
3. A 先做前台改造：`HomeView` 接 `productApi.page/categories` → 商品卡片加"加入购物车"→ 从 `/cart` 进入 B 的购物车 → `/checkout` 结算 → 支付 → `/orders` 查订单。
4. 注册新账号（`/register`）→ 登录 → 地址簿新增地址（结算页会自动读取 `GET /user/addresses`）→ 下单。
5. 后台补 用户/分类/商品/工单 四个页面，接口都在 `/api/user/admin/**`、`/api/product/admin/**`。
6. 联调通过后：`cd cloudmall-order && mvn test`、`operation` 同样跑一遍（B 的 36 个用例必须保持绿色），再合 `dev`。

---

## 8. 遗留事项与分工

| 事项 | 负责人 | 说明 |
| --- | --- | --- |
| 首页/商品列表/商品详情/注册/个人中心/工单前端页面 | A | 后端接口已就绪，B 的购物车/结算/订单页可直接串起来 |
| 后台用户/分类/商品/工单页面 | A | 接口已就绪 |
| 买家端 4 页 + 后台 3 页 + 数据看板 | B | ✅ 已完成、已推送 |
| 登录页真实登录 | B（临时跨边界） | A 可复用；如重构请保留 token 存储/跳转逻辑 |
| Docker compose（MySQL 3307/Nacos/禅道 8090） | 共同 | 需重启装 WSL2；目前用原生 MySQL/Nacos 顶替 |
| 禅道缺陷记录 | 共同 | 依赖禅道容器，环境就绪后补录 |
| 实训报告/截图 | 共同 | 模板 `微服务架构系统开发综合实训_学生项目设计报告模板.docx` 在仓库根目录（未入库） |

---

## 9. 提交与协作约定

- 分支：A 继续用 `feat/memberA-*`；合并 `dev` 前先 `git fetch && git merge origin/dev`，解决冲突后本地跑 `mvn -o test` 与 `npm run build`。
- 提交信息：`feat(user): ...`、`feat(product): ...`、`fix(web): ...`。
- 改动上述共享文件（`router/index.js`、`AdminLayout.vue`、`LoginView.vue`）前在群里说一声，避免互相覆盖。
- 有跨服务字段/路径要改，先看 `cloudmall-common/.../dto/internal/` 与 `FEIGN_CONTRACT.md`，**不要单方面改签名**；确需变更请双方同时改并跑一遍 B 的单测。

---

## 10. 联系方式与验收口径

- B 的验收口径（供 A 对照）：`mvn -o test -pl cloudmall-order,cloudmall-operation` 全绿；经网关完整链路"登录→加购→结算→用券→下单→支付→发货→收货"通过；后台看板/订单/优惠券页面数据与库一致。
- A 的验收口径建议：首页分类+分页搜索+排序可用、商品详情可加购、注册/登录可走通、个人中心 overview 有数据、后台 4 个管理页 CRUD 可用；`/doc.html` 里 A 的接口分组齐全。
