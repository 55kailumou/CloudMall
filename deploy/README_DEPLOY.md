# CloudMall Docker Compose 部署与运维手册

本文档说明如何通过 Docker Compose 一键编排 CloudMall 基础设施、全部 Java 微服务及 Vue 3 + Nginx 前端站点，并支持可选的 `cloudmall-product` 双实例负载均衡验证（`8082` + `8092`）。

---

## 一、容器与端口规划

| 服务名称 | 镜像 / 构建方式 | 宿主机端口 -> 容器端口 | 说明 |
| --- | --- | --- | --- |
| `cloudmall-mysql` | `mysql:8.0` | `3307 -> 3306` | 避开宿主机本地 `3306`，首次启动自动执行 `deploy/init-sql/01~04_*.sql` |
| `cloudmall-nacos` | `nacos/nacos-server:v2.3.2` | `8848 -> 8848`、`9848 -> 9848` | 单机模式（未启用鉴权），服务注册与发现中心 |
| `cloudmall-zentao` | `easysoft/zentao:latest` | `8090 -> 80` | 禅道项目管理与缺陷跟踪 |
| `cloudmall-gateway` | `deploy/Dockerfile.service` | `8080 -> 8080` | Spring Cloud Gateway 统一网关 + Knife4j 聚合文档（无 MySQL 依赖） |
| `cloudmall-user` | `deploy/Dockerfile.service` | `8081 -> 8081` | 用户、地址簿与客服工单服务 |
| `cloudmall-product` | `deploy/Dockerfile.service` | `8082 -> 8082` | 商品与库存服务（实例 1） |
| `cloudmall-product-2` | `deploy/Dockerfile.service` | `8092 -> 8092` | 商品与库存服务（实例 2，仅 `--profile lb` 启用） |
| `cloudmall-order` | `deploy/Dockerfile.service` | `8083 -> 8083` | 购物车、订单与 Quartz 超时关单服务 |
| `cloudmall-operation` | `deploy/Dockerfile.service` | `8084 -> 8084` | 优惠券、公告、操作日志与统计服务 |
| `cloudmall-web` | `cloudmall-web/Dockerfile` | `8088 -> 80` | Vue 3 前端静态站点 + Nginx 反向代理 `/api/` 与 Knife4j 路径 |

所有容器加入同一桥接网络 `cloudmall-net`：
- 容器内部通信使用服务名与容器端口，例如 `cloudmall-mysql:3306`、`cloudmall-nacos:8848`、`cloudmall-gateway:8080`。
- `deploy/docker-compose-app.yml` 中的 `cloudmall-net` 未声明 `external: true`，因此请始终与 `deploy/docker-compose-infra.yml` 合并执行（`-f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml`）。

---

## 二、环境前置要求

1. **Docker Desktop** 已启动且处于运行状态（Linux 容器模式）。
2. **JDK 17**（本仓库 Lombok 与系统默认 JDK 25 不兼容，打包时务必指定 JDK 17）。
3. **Maven 3.8+**（可使用系统 `mvn`，或直接使用 IntelliJ IDEA 自带 Maven）。
4. **PowerShell 5.1+**（Windows 执行验证与压测脚本）。

---

## 三、完整启动顺序

以下所有命令均在仓库根目录 `CloudMall/` 下执行（Windows PowerShell 5.1 语法）。

### 步骤 1：使用 JDK 17 执行 Maven 打包

`deploy/Dockerfile.service` 会从各模块 `target/<service>-*.jar` 拷贝可执行包，因此构建镜像前必须先打包全部后端模块：

```powershell
$env:JAVA_HOME = 'C:\Users\Admin\.jdks\ms-17.0.20.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# 若已配置全局 mvn，可直接运行 mvn；否则使用 IDEA 自带 mvn.cmd
$mvn = 'E:\02_DevToolchains\JetBrains\IntelliJ IDEA 2025.2.4\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'
& $mvn clean package -DskipTests
```

打包完成后确认以下 5 个可执行 JAR 均已生成（忽略 `.jar.original`）：
- `cloudmall-gateway/target/cloudmall-gateway-1.0.0-SNAPSHOT.jar`
- `cloudmall-user/target/cloudmall-user-1.0.0-SNAPSHOT.jar`
- `cloudmall-product/target/cloudmall-product-1.0.0-SNAPSHOT.jar`
- `cloudmall-order/target/cloudmall-order-1.0.0-SNAPSHOT.jar`
- `cloudmall-operation/target/cloudmall-operation-1.0.0-SNAPSHOT.jar`

### 步骤 2：启动基础设施层（MySQL / Nacos / ZenTao）

```powershell
docker compose -f deploy/docker-compose-infra.yml up -d
docker compose -f deploy/docker-compose-infra.yml ps
```

等待基础设施就绪（首次启动约 30~60 秒）：
- MySQL：确认 `cloudmall-mysql` 状态变为 `healthy`（健康检查通过且已完成 `01_init_user.sql` ~ `04_init_operation.sql` 初始化）。
- Nacos：访问 `http://localhost:8848/nacos` 能打开控制台（或 `Invoke-WebRequest http://localhost:8848/nacos/v1/console/health/readiness` 返回 `OK`）。

### 步骤 3：构建并启动应用层（单实例标准模式）

```powershell
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml up -d --build
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml ps
```

> 仅修改单个后端模块并重新打包时，可快速重建对应容器，例如：
> `docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml up -d --build cloudmall-product`

### 步骤 4（可选）：启用 `--profile lb` 启动 `cloudmall-product` 双实例

用于验证 Nacos 注册中心 + Spring Cloud LoadBalancer 轮询负载均衡（`8082` + `8092`）：

```powershell
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml --profile lb up -d --build
```

启动约 15~25 秒后，在 Nacos 控制台或通过接口确认 `cloudmall-product` 下存在 2 个健康实例（端口 `8082` 与 `8092`）：

```powershell
Invoke-RestMethod 'http://localhost:8848/nacos/v1/ns/instance/list?serviceName=cloudmall-product' | ConvertTo-Json -Depth 5
```

### 步骤 5：运行负载均衡验证与压力测试脚本

确认所有目标服务均已在 Nacos 注册且处于健康状态后执行：

```powershell
# 1. 双实例负载均衡、核心 API、权限越权与 /internal/** 隔离验证
powershell -ExecutionPolicy Bypass -File .\testing\scripts\verify-loadbalancer-and-api.ps1

# 2. 商品搜索并发压测 + 100 线程库存扣减防超卖压测（自动回滚恢复种子库存）
powershell -ExecutionPolicy Bypass -File .\testing\scripts\run-stress-test.ps1 -Mode all
```

也可单独运行指定压测模式：

```powershell
powershell -ExecutionPolicy Bypass -File .\testing\scripts\run-stress-test.ps1 -Mode search -Threads 50,100 -Loops 20
powershell -ExecutionPolicy Bypass -File .\testing\scripts\run-stress-test.ps1 -Mode oversell -Threads 100 -ProductId 1
```

---

## 四、服务访问地址汇总

| 入口 | 访问地址 | 说明 |
| --- | --- | --- |
| CloudMall 前端站点（Nginx） | `http://localhost:8088` | Vue 3 商城前台与管理后台，`/api/` 自动反代到网关 |
| Knife4j 网关聚合文档 | `http://localhost:8080/doc.html` | 汇总 4 个业务微服务 OpenAPI 文档（也可通过 `http://localhost:8088/doc.html` 访问） |
| Nacos 控制台 | `http://localhost:8848/nacos` | 查看服务实例与健康状态（单机模式无鉴权） |
| 禅道项目管理 | `http://localhost:8090` | 需求、任务、测试用例与缺陷闭环管理 |
| MySQL（宿主机直连） | `localhost:3307` | 用户 `root` / 密码 `root`（容器内地址为 `cloudmall-mysql:3306`） |

常用测试账号：`alice` / `123456`（普通买家），`admin` / `123456`（管理员）。

---

## 五、常用校验与停止命令

```powershell
# 静态校验 Compose 合并配置（即使 Docker Desktop 未启动也可执行）
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml config --quiet
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml --profile lb config --quiet

# 查看指定服务实时日志
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml logs -f cloudmall-gateway cloudmall-product

# 停止应用层（保留基础设施和数据卷）
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml --profile lb down

# 仅停止全部容器（不要加 -v，除非明确需要清空 MySQL / 禅道数据卷）
docker compose -f deploy/docker-compose-infra.yml -f deploy/docker-compose-app.yml --profile lb stop
```

---

## 六、常见问题排查（Troubleshooting）

1. **Docker Desktop 未启动**
   - 现象：`docker compose up` 或 `docker ps` 报错 `failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine`，或本地运行微服务直接退出（`NotifyCenter Start destroying Publisher`）。
   - 处理：先打开 Docker Desktop，等待引擎状态变为 `Engine running` 后再启动容器或本地服务。

2. **MySQL 端口混淆（`3306` vs `3307`）**
   - 现象：宿主机连接 `3306` 连到本地 `mysqld` 看不到 `cloudmall_*` 库，或容器内配置成 `3307` 导致 `Communications link failure`。
   - 处理：宿主机本地调试 / Navicat 连接统一使用 `localhost:3307`（避开本地 `3306`）；Docker 容器内通过 `deploy/docker-compose-app.yml` 环境变量统一覆盖为 `MYSQL_HOST=cloudmall-mysql`、`MYSQL_PORT=3306`。

3. **JDK 25 与 Lombok 不兼容（`TypeTag :: UNKNOWN`）**
   - 现象：`mvn package` 或 IDEA 编译报错 `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`。
   - 处理：将 `JAVA_HOME` 和 IDEA Project SDK 切换为 **JDK 17**（例如 `C:\Users\Admin\.jdks\ms-17.0.20.1`），确认 `java -version` 输出 `17.x` 后重新执行 `mvn clean package -DskipTests`。

4. **Nacos 尚未完全就绪导致微服务首启注册失败**
   - 现象：`docker-compose-infra.yml` 中的 `cloudmall-nacos` 未配置 `healthcheck`，应用容器可能在 Nacos JVM 启动完成前就开始注册并短暂报错或退出。
   - 处理：所有应用服务已配置 `restart: unless-stopped`，通常等待 20~40 秒会自动重连成功；也可先确认 `http://localhost:8848/nacos/v1/console/health/readiness` 返回 `OK`，再执行 `docker compose ... restart cloudmall-gateway cloudmall-user cloudmall-product cloudmall-order cloudmall-operation`。

5. **Windows 下构建 `cloudmall-web` 镜像缓慢或出现平台原生模块冲突**
   - 现象：`cloudmall-web/Dockerfile` 中 `COPY . .` 若未配置 `.dockerignore`，会把宿主机 Windows 下的 `node_modules/` 与 `dist/` 一并传给 Docker 构建上下文，导致传输慢或偶发 Rollup/esbuild 平台差异报错。
   - 处理：可在本地 `cloudmall-web/.dockerignore` 中排除 `node_modules` 和 `dist`，或在构建前先确保镜像构建上下文干净。

6. **镜像构建失败：`COPY ${SERVICE_NAME}/target/${SERVICE_NAME}-*.jar` 找不到文件**
   - 处理：确认已先在仓库根目录执行 JDK 17 的 `mvn clean package -DskipTests`，且对应模块的 `target/` 下存在可执行 JAR 包。
