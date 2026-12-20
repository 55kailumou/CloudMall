<#
.SYNOPSIS
    CloudMall 双实例负载均衡与网关 API 安全验证脚本（Windows PowerShell 5.1 兼容）

.DESCRIPTION
    本脚本用于阶段四联调验收，按顺序执行以下检查并输出 Markdown 汇总表格：
    1. 查询 Nacos 注册中心，校验 cloudmall-product 存在 2 个健康实例（8082 与 8092）。
    2. 连续向网关发送 12 次 GET /api/product/ping 请求，统计各端口命中次数，验证轮询负载均衡。
    3. 覆盖核心正常接口（分类、商品检索、登录、个人资料、管理员查询）、业务异常（1002 / 2001 / 400）、
       未认证拦截（401）、买家越权拦截（403）及内部接口外部访问隔离（403）。

.PARAMETER GatewayUrl
    网关地址，默认 http://localhost:8080

.PARAMETER NacosUrl
    Nacos 地址，默认 http://localhost:8848

.PARAMETER PingCount
    负载均衡探活请求次数，默认 12

.PARAMETER ExpectedPorts
    期望命中的商品服务端口列表，默认 @(8082, 8092)

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\testing\scripts\verify-loadbalancer-and-api.ps1

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\testing\scripts\verify-loadbalancer-and-api.ps1 -PingCount 16 -GatewayUrl http://localhost:8080
#>
[CmdletBinding()]
param(
    [string]$GatewayUrl = 'http://localhost:8080',
    [string]$NacosUrl = 'http://localhost:8848',
    [int]$PingCount = 12,
    [int[]]$ExpectedPorts = @(8082, 8092)
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

# 去除 URL 末尾多余斜杠
$GatewayUrl = $GatewayUrl.TrimEnd('/')
$NacosUrl = $NacosUrl.TrimEnd('/')

$results = New-Object System.Collections.Generic.List[object]

function Add-CheckResult {
    param(
        [string]$Item,
        [string]$Endpoint,
        [string]$Expected,
        [string]$ActualHttp,
        [string]$ActualCode,
        [bool]$Passed,
        [string]$Note = ''
    )
    $results.Add([PSCustomObject]@{
        Item       = $Item
        Endpoint   = $Endpoint
        Expected   = $Expected
        ActualHttp = $ActualHttp
        ActualCode = $ActualCode
        Status     = if ($Passed) { 'PASS' } else { 'FAIL' }
        Note       = $Note
    })
}

function Invoke-CloudMallRequest {
    param(
        [string]$Method,
        [string]$Uri,
        [hashtable]$Headers = @{},
        [string]$Body = $null
    )

    $params = @{
        Method          = $Method
        Uri             = $Uri
        UseBasicParsing = $true
        TimeoutSec      = 15
    }
    if ($Headers.Count -gt 0) {
        $params['Headers'] = $Headers
    }
    if (-not [string]::IsNullOrEmpty($Body)) {
        $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes($Body)
        $params['ContentType'] = 'application/json; charset=utf-8'
    }

    $statusCode = -1
    $content = ''
    $errorMessage = ''

    try {
        $resp = Invoke-WebRequest @params
        $statusCode = [int]$resp.StatusCode
        $content = [string]$resp.Content
    }
    catch {
        $webResp = $null
        if ($null -ne $_.Exception -and ($_.Exception.PSObject.Properties.Name -contains 'Response')) {
            $webResp = $_.Exception.Response
        }
        if ($null -ne $webResp) {
            try {
                $statusCode = [int]$webResp.StatusCode.value__
            }
            catch {
                $statusCode = [int]$webResp.StatusCode
            }
            if ($null -ne $_.ErrorDetails -and -not [string]::IsNullOrWhiteSpace($_.ErrorDetails.Message)) {
                $content = [string]$_.ErrorDetails.Message
            }
            else {
                $stream = $null
                $reader = $null
                try {
                    $stream = $webResp.GetResponseStream()
                    if ($null -ne $stream) {
                        if ($stream.CanSeek) { $stream.Position = 0 }
                        $reader = New-Object System.IO.StreamReader($stream, [System.Text.Encoding]::UTF8)
                        $content = $reader.ReadToEnd()
                    }
                }
                catch {
                    $content = ''
                }
                finally {
                    if ($null -ne $reader) { $reader.Dispose() }
                    if ($null -ne $stream) { $stream.Dispose() }
                }
            }
        }
        else {
            $errorMessage = $_.Exception.Message
        }
    }

    $json = $null
    if (-not [string]::IsNullOrWhiteSpace($content)) {
        try {
            $json = $content | ConvertFrom-Json
        }
        catch {
            $json = $null
        }
    }

    return [PSCustomObject]@{
        StatusCode = $statusCode
        Content    = $content
        Json       = $json
        Error      = $errorMessage
    }
}

function Get-BizCodeText {
    param($Resp)
    if ($null -ne $Resp.Json -and ($Resp.Json.PSObject.Properties.Name -contains 'code')) {
        return [string]$Resp.Json.code
    }
    return '-'
}

Write-Host '============================================================' -ForegroundColor Cyan
Write-Host ' CloudMall 双实例负载均衡与网关 API 安全验证' -ForegroundColor Cyan
Write-Host " Gateway: $GatewayUrl | Nacos: $NacosUrl" -ForegroundColor Cyan
Write-Host '============================================================' -ForegroundColor Cyan

# ------------------------------------------------------------
# 1. 查询 Nacos 注册中心，校验 cloudmall-product 双健康实例
# ------------------------------------------------------------
$nacosListUrl = "$NacosUrl/nacos/v1/ns/instance/list?serviceName=cloudmall-product"
$nacosResp = Invoke-CloudMallRequest -Method 'GET' -Uri $nacosListUrl
$healthyPorts = New-Object System.Collections.Generic.List[int]

if ($nacosResp.StatusCode -eq 200 -and $null -ne $nacosResp.Json -and ($nacosResp.Json.PSObject.Properties.Name -contains 'hosts')) {
    foreach ($hostItem in $nacosResp.Json.hosts) {
        if ($hostItem.healthy -eq $true -and $hostItem.enabled -eq $true) {
            $healthyPorts.Add([int]$hostItem.port)
        }
    }
    $sortedPorts = ($healthyPorts | Sort-Object) -join ', '
    $allExpectedHealthy = $true
    foreach ($p in $ExpectedPorts) {
        if (-not $healthyPorts.Contains([int]$p)) {
            $allExpectedHealthy = $false
        }
    }
    $nacosPassed = ($healthyPorts.Count -ge $ExpectedPorts.Count) -and $allExpectedHealthy
    Add-CheckResult -Item 'Nacos 双实例健康检查' `
        -Endpoint 'GET /nacos/v1/ns/instance/list?serviceName=cloudmall-product' `
        -Expected ("HTTP 200, 健康端口含 " + ($ExpectedPorts -join '/')) `
        -ActualHttp ([string]$nacosResp.StatusCode) `
        -ActualCode '-' `
        -Passed $nacosPassed `
        -Note ("健康实例数=$($healthyPorts.Count), 端口=[$sortedPorts]")
}
else {
    $noteText = if ($nacosResp.Error) { $nacosResp.Error } else { '无法解析 hosts 列表' }
    Add-CheckResult -Item 'Nacos 双实例健康检查' `
        -Endpoint 'GET /nacos/v1/ns/instance/list?serviceName=cloudmall-product' `
        -Expected ("HTTP 200, 健康端口含 " + ($ExpectedPorts -join '/')) `
        -ActualHttp ([string]$nacosResp.StatusCode) `
        -ActualCode '-' `
        -Passed $false `
        -Note $noteText
}

# ------------------------------------------------------------
# 2. 连续发送 12 次探活请求，验证轮询负载均衡（8082 vs 8092）
# ------------------------------------------------------------
$portHits = @{}
foreach ($p in $ExpectedPorts) {
    $portHits[[string]$p] = 0
}
$pingFailures = 0

for ($i = 1; $i -le $PingCount; $i++) {
    $pingResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/product/ping"
    if ($pingResp.StatusCode -eq 200 -and $null -ne $pingResp.Json -and [string]$pingResp.Json.code -eq '200' -and ($pingResp.Json.PSObject.Properties.Name -contains 'data') -and $null -ne $pingResp.Json.data -and ($pingResp.Json.data.PSObject.Properties.Name -contains 'port')) {
        $hitPort = [string]$pingResp.Json.data.port
        if (-not $portHits.ContainsKey($hitPort)) {
            $portHits[$hitPort] = 0
        }
        $portHits[$hitPort] = [int]$portHits[$hitPort] + 1
    }
    else {
        $pingFailures++
    }
}

$allPortsHit = $true
$distParts = New-Object System.Collections.Generic.List[string]
foreach ($k in ($portHits.Keys | Sort-Object)) {
    $distParts.Add("${k}:$($portHits[$k])")
}
foreach ($p in $ExpectedPorts) {
    if ([int]$portHits[[string]$p] -le 0) {
        $allPortsHit = $false
    }
}
$lbPassed = ($pingFailures -eq 0) -and $allPortsHit
Add-CheckResult -Item "网关轮询探活 (${PingCount}次)" `
    -Endpoint 'GET /api/product/ping' `
    -Expected ("HTTP 200, 命中全部端口 " + ($ExpectedPorts -join '/')) `
    -ActualHttp $(if ($pingFailures -eq 0) { '200' } else { "失败${pingFailures}次" }) `
    -ActualCode $(if ($pingFailures -eq 0) { '200' } else { 'MIX' }) `
    -Passed $lbPassed `
    -Note ("端口命中分布: " + ($distParts -join ', '))

# ------------------------------------------------------------
# 3. 核心正常接口与登录态获取
# ------------------------------------------------------------
$catResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/product/categories"
$catCode = Get-BizCodeText $catResp
Add-CheckResult -Item '公开查询商品分类' `
    -Endpoint 'GET /api/product/categories' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$catResp.StatusCode) `
    -ActualCode $catCode `
    -Passed ($catResp.StatusCode -eq 200 -and $catCode -eq '200') `
    -Note $catResp.Error

$prodResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/product/products?pageNum=1&pageSize=12&sort=sales"
$prodCode = Get-BizCodeText $prodResp
Add-CheckResult -Item '公开分页检索商品' `
    -Endpoint 'GET /api/product/products?pageNum=1&pageSize=12&sort=sales' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$prodResp.StatusCode) `
    -ActualCode $prodCode `
    -Passed ($prodResp.StatusCode -eq 200 -and $prodCode -eq '200') `
    -Note $prodResp.Error

$userToken = ''
$aliceBody = '{"username":"alice","password":"123456"}'
$aliceResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/api/user/auth/login" -Body $aliceBody
$aliceCode = Get-BizCodeText $aliceResp
if ($aliceResp.StatusCode -eq 200 -and $aliceCode -eq '200' -and ($aliceResp.Json.PSObject.Properties.Name -contains 'data') -and $null -ne $aliceResp.Json.data -and ($aliceResp.Json.data.PSObject.Properties.Name -contains 'token')) {
    $userToken = [string]$aliceResp.Json.data.token
}
Add-CheckResult -Item '买家登录 (alice)' `
    -Endpoint 'POST /api/user/auth/login' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$aliceResp.StatusCode) `
    -ActualCode $aliceCode `
    -Passed (-not [string]::IsNullOrEmpty($userToken)) `
    -Note $(if ($aliceResp.Error) { $aliceResp.Error } else { '获取 userToken' })

$adminToken = ''
$adminBody = '{"username":"admin","password":"123456"}'
$adminResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/api/user/auth/login" -Body $adminBody
$adminCode = Get-BizCodeText $adminResp
if ($adminResp.StatusCode -eq 200 -and $adminCode -eq '200' -and ($adminResp.Json.PSObject.Properties.Name -contains 'data') -and $null -ne $adminResp.Json.data -and ($adminResp.Json.data.PSObject.Properties.Name -contains 'token')) {
    $adminToken = [string]$adminResp.Json.data.token
}
Add-CheckResult -Item '管理员登录 (admin)' `
    -Endpoint 'POST /api/user/auth/login' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$adminResp.StatusCode) `
    -ActualCode $adminCode `
    -Passed (-not [string]::IsNullOrEmpty($adminToken)) `
    -Note $(if ($adminResp.Error) { $adminResp.Error } else { '获取 adminToken' })

$buyerHeaders = @{}
if (-not [string]::IsNullOrEmpty($userToken)) {
    $buyerHeaders['Authorization'] = "Bearer $userToken"
}
$profileResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/user/profile" -Headers $buyerHeaders
$profileCode = Get-BizCodeText $profileResp
Add-CheckResult -Item '已登录查询个人资料' `
    -Endpoint 'GET /api/user/profile' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$profileResp.StatusCode) `
    -ActualCode $profileCode `
    -Passed ($profileResp.StatusCode -eq 200 -and $profileCode -eq '200') `
    -Note $profileResp.Error

$adminHeaders = @{}
if (-not [string]::IsNullOrEmpty($adminToken)) {
    $adminHeaders['Authorization'] = "Bearer $adminToken"
}
$adminUsersResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/user/admin/users?pageNum=1&pageSize=10" -Headers $adminHeaders
$adminUsersCode = Get-BizCodeText $adminUsersResp
Add-CheckResult -Item '管理员查询用户列表' `
    -Endpoint 'GET /api/user/admin/users' `
    -Expected 'HTTP 200 / code 200' `
    -ActualHttp ([string]$adminUsersResp.StatusCode) `
    -ActualCode $adminUsersCode `
    -Passed ($adminUsersResp.StatusCode -eq 200 -and $adminUsersCode -eq '200') `
    -Note $adminUsersResp.Error

# ------------------------------------------------------------
# 4. 异常、越权与内部接口隔离安全测试
# ------------------------------------------------------------
$wrongPwdBody = '{"username":"alice","password":"wrong_password_123"}'
$wrongPwdResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/api/user/auth/login" -Body $wrongPwdBody
$wrongPwdCode = Get-BizCodeText $wrongPwdResp
Add-CheckResult -Item '错误密码登录校验' `
    -Endpoint 'POST /api/user/auth/login' `
    -Expected 'HTTP 200 / code 1002' `
    -ActualHttp ([string]$wrongPwdResp.StatusCode) `
    -ActualCode $wrongPwdCode `
    -Passed ($wrongPwdResp.StatusCode -eq 200 -and $wrongPwdCode -eq '1002') `
    -Note 'GlobalExceptionHandler 封装业务码'

$unauthResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/user/profile"
$unauthCode = Get-BizCodeText $unauthResp
Add-CheckResult -Item '未登录访问受保护接口' `
    -Endpoint 'GET /api/user/profile' `
    -Expected 'HTTP 401 / code 401' `
    -ActualHttp ([string]$unauthResp.StatusCode) `
    -ActualCode $unauthCode `
    -Passed ($unauthResp.StatusCode -eq 401 -and $unauthCode -eq '401') `
    -Note '网关 JWT 过滤器拦截'

$forbiddenResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/user/admin/users" -Headers $buyerHeaders
$forbiddenCode = Get-BizCodeText $forbiddenResp
Add-CheckResult -Item '买家越权访问后台接口' `
    -Endpoint 'GET /api/user/admin/users (buyer)' `
    -Expected 'HTTP 403 / code 403' `
    -ActualHttp ([string]$forbiddenResp.StatusCode) `
    -ActualCode $forbiddenCode `
    -Passed ($forbiddenResp.StatusCode -eq 403 -and $forbiddenCode -eq '403') `
    -Note '网关角色权限校验拦截'

$internalDirectResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/internal/product/batch" -Body '[1]'
$internalDirectCode = Get-BizCodeText $internalDirectResp
Add-CheckResult -Item '内部接口隔离(直连路径)' `
    -Endpoint 'POST /internal/product/batch' `
    -Expected 'HTTP 403/404 (网关阻断)' `
    -ActualHttp ([string]$internalDirectResp.StatusCode) `
    -ActualCode $internalDirectCode `
    -Passed (@(403, 404) -contains $internalDirectResp.StatusCode) `
    -Note '未暴露外部路由，禁止外部经网关访问 /internal/**'

$internalPrefixedResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/api/product/internal/product/batch" -Body '[1]'
$internalPrefixedCode = Get-BizCodeText $internalPrefixedResp
Add-CheckResult -Item '内部接口隔离(服务前缀)' `
    -Endpoint 'POST /api/product/internal/product/batch' `
    -Expected 'HTTP 403 / code 403' `
    -ActualHttp ([string]$internalPrefixedResp.StatusCode) `
    -ActualCode $internalPrefixedCode `
    -Passed ($internalPrefixedResp.StatusCode -eq 403 -and $internalPrefixedCode -eq '403') `
    -Note 'JwtAuthGlobalFilter 拦截含 /internal/ 请求'

$invalidRegBody = '{"username":"a","password":"12","nickname":"","phone":"bad_phone"}'
$invalidRegResp = Invoke-CloudMallRequest -Method 'POST' -Uri "$GatewayUrl/api/user/auth/register" -Body $invalidRegBody
$invalidRegCode = Get-BizCodeText $invalidRegResp
Add-CheckResult -Item '非法注册参数校验' `
    -Endpoint 'POST /api/user/auth/register' `
    -Expected 'HTTP 200 / code 400' `
    -ActualHttp ([string]$invalidRegResp.StatusCode) `
    -ActualCode $invalidRegCode `
    -Passed ($invalidRegResp.StatusCode -eq 200 -and $invalidRegCode -eq '400') `
    -Note 'ErrorCode.BAD_REQUEST'

$notFoundResp = Invoke-CloudMallRequest -Method 'GET' -Uri "$GatewayUrl/api/product/products/999999"
$notFoundCode = Get-BizCodeText $notFoundResp
Add-CheckResult -Item '不存在商品详情查询' `
    -Endpoint 'GET /api/product/products/999999' `
    -Expected 'HTTP 200 / code 2001' `
    -ActualHttp ([string]$notFoundResp.StatusCode) `
    -ActualCode $notFoundCode `
    -Passed ($notFoundResp.StatusCode -eq 200 -and $notFoundCode -eq '2001') `
    -Note 'ErrorCode.PRODUCT_NOT_FOUND'

# ------------------------------------------------------------
# 5. 输出 Markdown 汇总报告
# ------------------------------------------------------------
Write-Host ''
Write-Host '### 负载均衡命中分布（GET /api/product/ping）' -ForegroundColor Yellow
Write-Host ''
Write-Host '| 实例端口 | 命中次数 | 占比 |'
Write-Host '| --- | ---: | ---: |'
$totalHits = 0
foreach ($v in $portHits.Values) {
    $totalHits += [int]$v
}
foreach ($k in ($portHits.Keys | Sort-Object)) {
    $cnt = [int]$portHits[$k]
    $pct = if ($totalHits -gt 0) { [math]::Round(($cnt * 100.0) / $totalHits, 1) } else { 0.0 }
    Write-Host ("| {0} | {1} | {2}% |" -f $k, $cnt, $pct)
}

Write-Host ''
Write-Host '### 接口与安全验收汇总表' -ForegroundColor Yellow
Write-Host ''
Write-Host '| 检查项 | 接口路径 | 预期结果 | 实际HTTP | 实际业务码 | 状态 | 备注 |'
Write-Host '| --- | --- | --- | :---: | :---: | :---: | --- |'
foreach ($r in $results) {
    $safeNote = ([string]$r.Note) -replace '\|', '/'
    Write-Host ("| {0} | ``{1}`` | {2} | {3} | {4} | {5} | {6} |" -f `
        $r.Item, $r.Endpoint, $r.Expected, $r.ActualHttp, $r.ActualCode, $r.Status, $safeNote)
}

$failedItems = @($results | Where-Object { $_.Status -eq 'FAIL' })
$passCount = $results.Count - $failedItems.Count
Write-Host ''
if ($failedItems.Count -eq 0) {
    Write-Host "验收完成：全部 $($results.Count) 项检查通过。" -ForegroundColor Green
    exit 0
}
else {
    Write-Host "验收未通过：$passCount / $($results.Count) 项通过，$($failedItems.Count) 项失败。" -ForegroundColor Red
    exit 1
}
