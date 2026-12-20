<#
.SYNOPSIS
    CloudMall stress test runner (JMeter 5.6.3 CLI when installed, otherwise multi-threaded .NET RunspacePool + HttpClient).
.DESCRIPTION
    Supports two scenarios:
      - search:   Read-only concurrent benchmark against GET /api/product/products?pageNum=1&pageSize=12&sort=sales and GET /api/product/categories.
      - oversell: Synchronized burst deduct test against POST /internal/product/stock/deduct with exact stock verification and full rollback.
    Compatible with Windows PowerShell 5.1.
#>
[CmdletBinding()]
param(
    [ValidateSet('search', 'oversell', 'all')]
    [string]$Mode = 'all',
    [int[]]$Threads = @(50, 100),
    [int]$Loops = 20,
    [int]$ProductId = 1,
    [string]$GatewayUrl = 'http://localhost:8080',
    [string]$ProductDirectUrl = 'http://localhost:8082'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.Net.Http
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$GatewayUrl = $GatewayUrl.TrimEnd('/')
$ProductDirectUrl = $ProductDirectUrl.TrimEnd('/')

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$TestingDir = Split-Path -Parent $ScriptDir
$JmeterDir = Join-Path $TestingDir 'jmeter'
$ReportDir = Join-Path $TestingDir 'reports'

$SearchJmx = Join-Path $JmeterDir '01_product_search_stress.jmx'
$OversellJmx = Join-Path $JmeterDir '02_stock_deduct_oversell_stress.jmx'

if (-not $Threads -or $Threads.Count -eq 0) {
    throw 'At least one thread count must be specified.'
}
foreach ($tc in $Threads) {
    if ($tc -lt 1) {
        throw "Invalid thread count: $tc. Must be >= 1."
    }
}
if ($Loops -lt 1) {
    throw "Invalid Loops value: $Loops. Must be >= 1."
}

$MaxThreads = [int](($Threads | Measure-Object -Maximum).Maximum)
[System.Net.ServicePointManager]::DefaultConnectionLimit = [Math]::Max(512, $MaxThreads * 4)
[System.Net.ServicePointManager]::Expect100Continue = $false

$JmeterCmd = Get-Command jmeter -ErrorAction SilentlyContinue
$RunTimestamp = Get-Date -Format 'yyyyMMdd-HHmmss'

function Get-Percentile {
    param(
        [double[]]$SortedValues,
        [double]$Percentile
    )
    if (-not $SortedValues -or $SortedValues.Count -eq 0) {
        return 0.0
    }
    $rank = [int][Math]::Ceiling(($Percentile / 100.0) * $SortedValues.Count)
    $index = [Math]::Max(0, [Math]::Min($SortedValues.Count - 1, $rank - 1))
    return [double]$SortedValues[$index]
}

function Format-MetricsRow {
    param(
        [int]$ThreadCount,
        [string]$Label,
        [double[]]$Latencies,
        [int]$SuccessCount,
        [double]$DurationSec
    )
    $total = if ($Latencies) { $Latencies.Count } else { 0 }
    if ($total -eq 0) {
        return "| $ThreadCount | $Label | 0 | 0 | 0.00% | 0.00 | 0.00 | 0.00 | 0.00 |"
    }
    $sorted = [double[]]$Latencies.Clone()
    [Array]::Sort($sorted)
    $sum = 0.0
    foreach ($v in $sorted) {
        $sum += $v
    }
    $avg = $sum / $total
    $p95 = Get-Percentile -SortedValues $sorted -Percentile 95.0
    $p99 = Get-Percentile -SortedValues $sorted -Percentile 99.0
    $errorPct = (($total - $SuccessCount) / [double]$total) * 100.0
    $tps = if ($DurationSec -gt 0.0) { $total / $DurationSec } else { 0.0 }

    return ("| {0} | {1} | {2} | {3} | {4:F2}% | {5:F2} | {6:F2} | {7:F2} | {8:F2} |" -f
        $ThreadCount, $Label, $total, $SuccessCount, $errorPct, $avg, $p95, $p99, $tps)
}

function Get-UrlHostPort {
    param([string]$Url)
    $uri = [Uri]$Url
    $port = $uri.Port
    if ($port -le 0) {
        if ($uri.Scheme -eq 'https') {
            $port = 443
        } else {
            $port = 80
        }
    }
    return @{
        Host = $uri.Host
        Port = $port
    }
}

function Invoke-ProductBatchQuery {
    param(
        [System.Net.Http.HttpClient]$HttpClient,
        [string]$BaseUrl,
        [int]$TargetProductId
    )
    $url = "$BaseUrl/internal/product/batch"
    $payload = "[$TargetProductId]"
    $content = [System.Net.Http.StringContent]::new($payload, [System.Text.Encoding]::UTF8, 'application/json')
    $resp = $null
    try {
        $resp = $HttpClient.PostAsync($url, $content).GetAwaiter().GetResult()
        $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if (-not $resp.IsSuccessStatusCode) {
            throw "POST $url failed with HTTP $([int]$resp.StatusCode): $body"
        }
        $parsed = $body | ConvertFrom-Json
        if ($parsed.code -ne 200) {
            throw "POST $url returned business code $($parsed.code): $($parsed.message)"
        }
        if (-not $parsed.data -or $parsed.data.Count -eq 0) {
            throw "Product ID $TargetProductId not found via POST $url"
        }
        return $parsed.data[0]
    }
    finally {
        if ($resp) { $resp.Dispose() }
        if ($content) { $content.Dispose() }
    }
}

function Invoke-StockRollback {
    param(
        [System.Net.Http.HttpClient]$HttpClient,
        [string]$BaseUrl,
        [string]$OrderNo,
        [int]$TargetProductId,
        [int]$Quantity
    )
    $url = "$BaseUrl/internal/product/stock/rollback"
    $payload = ('{{"orderNo":"{0}","items":[{{"productId":{1},"quantity":{2}}}]}}' -f $OrderNo, $TargetProductId, $Quantity)
    $content = [System.Net.Http.StringContent]::new($payload, [System.Text.Encoding]::UTF8, 'application/json')
    $resp = $null
    try {
        $resp = $HttpClient.PostAsync($url, $content).GetAwaiter().GetResult()
        $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        if (-not $resp.IsSuccessStatusCode) {
            return $false
        }
        $parsed = $body | ConvertFrom-Json
        return ($parsed.code -eq 200)
    }
    catch {
        Write-Warning "Rollback failed for orderNo=${OrderNo}: $($_.Exception.Message)"
        return $false
    }
    finally {
        if ($resp) { $resp.Dispose() }
        if ($content) { $content.Dispose() }
    }
}

function Invoke-JtlSummaryPrint {
    param(
        [string]$JtlPath,
        [int]$ThreadCount
    )
    if (-not (Test-Path $JtlPath)) {
        Write-Warning "JTL file not found: $JtlPath"
        return
    }
    $rows = @(Import-Csv -Path $JtlPath)
    if ($rows.Count -eq 0) {
        Write-Warning "JTL file is empty: $JtlPath"
        return
    }
    $allTimes = New-Object System.Collections.Generic.List[double]
    $allOk = 0
    $minStart = [double]::MaxValue
    $maxEnd = [double]::MinValue
    $byLabel = @{}

    foreach ($row in $rows) {
        $ts = [double]$row.timeStamp
        $elapsed = [double]$row.elapsed
        $endTs = $ts + $elapsed
        if ($ts -lt $minStart) { $minStart = $ts }
        if ($endTs -gt $maxEnd) { $maxEnd = $endTs }
        $isOk = ($row.success -eq 'true')
        $lbl = [string]$row.label
        if (-not $byLabel.ContainsKey($lbl)) {
            $byLabel[$lbl] = @{
                Times = New-Object System.Collections.Generic.List[double]
                Ok = 0
            }
        }
        $byLabel[$lbl].Times.Add($elapsed)
        $allTimes.Add($elapsed)
        if ($isOk) {
            $byLabel[$lbl].Ok++
            $allOk++
        }
    }
    $durSec = [Math]::Max(0.001, ($maxEnd - $minStart) / 1000.0)
    foreach ($lbl in ($byLabel.Keys | Sort-Object)) {
        Write-Output (Format-MetricsRow -ThreadCount $ThreadCount -Label $lbl -Latencies $byLabel[$lbl].Times.ToArray() -SuccessCount $byLabel[$lbl].Ok -DurationSec $durSec)
    }
    Write-Output (Format-MetricsRow -ThreadCount $ThreadCount -Label 'TOTAL' -Latencies $allTimes.ToArray() -SuccessCount $allOk -DurationSec $durSec)
}

function Invoke-SearchBenchmarkJmeter {
    if (-not (Test-Path $SearchJmx)) {
        throw "JMeter test plan not found: $SearchJmx"
    }
    $gw = Get-UrlHostPort -Url $GatewayUrl
    Write-Output ''
    Write-Output "### Search Benchmark (JMeter CLI: $($JmeterCmd.Source))"
    Write-Output ''
    Write-Output '| Threads | Endpoint | Total | Success | Error% | Avg(ms) | P95(ms) | P99(ms) | TPS |'
    Write-Output '| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |'

    foreach ($t in $Threads) {
        $runDir = Join-Path $ReportDir "search-$t-$RunTimestamp"
        $jtlPath = Join-Path $runDir 'results.jtl'
        $htmlDir = Join-Path $runDir 'html'
        New-Item -ItemType Directory -Path $runDir -Force | Out-Null

        & $JmeterCmd.Source -n -t $SearchJmx "-Jhost=$($gw.Host)" "-Jport=$($gw.Port)" "-Jthreads=$t" '-Jrampup=5' "-Jloops=$Loops" -l $jtlPath -e -o $htmlDir | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw "JMeter search test failed for threads=$t (exit code $LASTEXITCODE)"
        }
        Invoke-JtlSummaryPrint -JtlPath $jtlPath -ThreadCount $t
    }
}

function Invoke-SearchBenchmarkDotNet {
    param([System.Net.Http.HttpClient]$HttpClient)

    $endpoints = @(
        @{ Name = 'GET /api/product/products'; Url = "$GatewayUrl/api/product/products?pageNum=1&pageSize=12&sort=sales" },
        @{ Name = 'GET /api/product/categories'; Url = "$GatewayUrl/api/product/categories" }
    )

    Write-Output ''
    Write-Output '### Search Benchmark (.NET RunspacePool + HttpClient; jmeter not found on PATH)'
    Write-Output ''
    Write-Output '| Threads | Endpoint | Total | Success | Error% | Avg(ms) | P95(ms) | P99(ms) | TPS |'
    Write-Output '| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |'

    $workerScript = {
        param(
            [System.Net.Http.HttpClient]$Client,
            [object[]]$Targets,
            [int]$IterCount
        )
        $results = New-Object System.Collections.Generic.List[object] ($IterCount * $Targets.Count)
        $code200Regex = [regex]'"code"\s*:\s*200(?![0-9])'
        for ($i = 0; $i -lt $IterCount; $i++) {
            foreach ($target in $Targets) {
                $sw = [System.Diagnostics.Stopwatch]::StartNew()
                $ok = $false
                $resp = $null
                try {
                    $resp = $Client.GetAsync($target.Url).GetAwaiter().GetResult()
                    $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
                    $status = [int]$resp.StatusCode
                    if ($status -ge 200 -and $status -lt 300 -and $code200Regex.IsMatch($body)) {
                        $ok = $true
                    }
                }
                catch {
                    $ok = $false
                }
                finally {
                    $sw.Stop()
                    if ($resp) { $resp.Dispose() }
                }
                $results.Add([PSCustomObject]@{
                    Endpoint = $target.Name
                    ElapsedMs = $sw.Elapsed.TotalMilliseconds
                    Success = $ok
                })
            }
        }
        return ,$results.ToArray()
    }

    foreach ($t in $Threads) {
        $pool = [runspacefactory]::CreateRunspacePool(1, $t)
        $pool.Open()
        $handles = New-Object System.Collections.Generic.List[object] $t
        $swTotal = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            for ($w = 0; $w -lt $t; $w++) {
                $ps = [powershell]::Create()
                $ps.RunspacePool = $pool
                [void]$ps.AddScript($workerScript).AddArgument($HttpClient).AddArgument($endpoints).AddArgument($Loops)
                $asyncResult = $ps.BeginInvoke()
                $handles.Add([PSCustomObject]@{ Ps = $ps; Async = $asyncResult })
            }

            $allLatencies = New-Object System.Collections.Generic.List[double] ($t * $Loops * $endpoints.Count)
            $allSuccess = 0
            $byEndpoint = @{}
            foreach ($ep in $endpoints) {
                $byEndpoint[$ep.Name] = @{
                    Times = New-Object System.Collections.Generic.List[double] ($t * $Loops)
                    Ok = 0
                }
            }

            foreach ($h in $handles) {
                $workerOut = $h.Ps.EndInvoke($h.Async)
                foreach ($item in $workerOut) {
                    if ($item -is [array]) {
                        foreach ($rec in $item) {
                            $allLatencies.Add([double]$rec.ElapsedMs)
                            $byEndpoint[$rec.Endpoint].Times.Add([double]$rec.ElapsedMs)
                            if ($rec.Success) {
                                $allSuccess++
                                $byEndpoint[$rec.Endpoint].Ok++
                            }
                        }
                    } else {
                        $allLatencies.Add([double]$item.ElapsedMs)
                        $byEndpoint[$item.Endpoint].Times.Add([double]$item.ElapsedMs)
                        if ($item.Success) {
                            $allSuccess++
                            $byEndpoint[$item.Endpoint].Ok++
                        }
                    }
                }
            }
            $swTotal.Stop()
            $durationSec = [Math]::Max(0.001, $swTotal.Elapsed.TotalSeconds)

            foreach ($ep in $endpoints) {
                $bucket = $byEndpoint[$ep.Name]
                Write-Output (Format-MetricsRow -ThreadCount $t -Label $ep.Name -Latencies $bucket.Times.ToArray() -SuccessCount $bucket.Ok -DurationSec $durationSec)
            }
            Write-Output (Format-MetricsRow -ThreadCount $t -Label 'TOTAL' -Latencies $allLatencies.ToArray() -SuccessCount $allSuccess -DurationSec $durationSec)
        }
        finally {
            foreach ($h in $handles) {
                $h.Ps.Dispose()
            }
            $pool.Close()
            $pool.Dispose()
        }
    }
}

function Invoke-OversellBenchmarkJmeter {
    param([System.Net.Http.HttpClient]$HttpClient)

    if (-not (Test-Path $OversellJmx)) {
        throw "JMeter test plan not found: $OversellJmx"
    }
    $prod = Get-UrlHostPort -Url $ProductDirectUrl
    $beforeProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
    $initialStock = [int]$beforeProd.stock
    $initialSales = [int]$beforeProd.sales
    $expectedSuccess = [Math]::Min($initialStock, $MaxThreads)

    $runDir = Join-Path $ReportDir "oversell-$MaxThreads-$RunTimestamp"
    $jtlPath = Join-Path $runDir 'results.jtl'
    $htmlDir = Join-Path $runDir 'html'
    New-Item -ItemType Directory -Path $runDir -Force | Out-Null

    Write-Output ''
    Write-Output "### Oversell Benchmark (JMeter CLI: $($JmeterCmd.Source))"
    Write-Output ''
    Write-Output "Target productId=$ProductId ($($beforeProd.name)), initialStock=$initialStock, initialSales=$initialSales, threads=$MaxThreads"

    $afterStock = $initialStock
    $afterSales = $initialSales
    $deducted = 0
    try {
        & $JmeterCmd.Source -n -t $OversellJmx "-Jhost=$($prod.Host)" "-Jport=$($prod.Port)" "-Jthreads=$MaxThreads" "-JproductId=$ProductId" -l $jtlPath -e -o $htmlDir | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw "JMeter oversell test failed (exit code $LASTEXITCODE)"
        }
        $afterProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
        $afterStock = [int]$afterProd.stock
        $afterSales = [int]$afterProd.sales
        $deducted = $initialStock - $afterStock
        $passed = ($deducted -eq $expectedSuccess) -and ($afterStock -ge 0)
        $statusText = if ($passed) { 'PASS' } else { 'FAIL' }

        Write-Output ''
        Write-Output '| Metric | Value |'
        Write-Output '| --- | ---: |'
        Write-Output "| Initial Stock | $initialStock |"
        Write-Output "| Concurrent Threads | $MaxThreads |"
        Write-Output "| Expected Success | $expectedSuccess |"
        Write-Output "| Actual Deducted | $deducted |"
        Write-Output "| Remaining Stock | $afterStock |"
        Write-Output "| Sales Delta | $($afterSales - $initialSales) |"
        Write-Output "| Oversell Check | $statusText |"

        Write-Output ''
        Write-Output '| Threads | Endpoint | Total | Success | Error% | Avg(ms) | P95(ms) | P99(ms) | TPS |'
        Write-Output '| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |'
        Invoke-JtlSummaryPrint -JtlPath $jtlPath -ThreadCount $MaxThreads

        if (-not $passed) {
            throw "Oversell check FAILED: expectedDeducted=$expectedSuccess, actualDeducted=$deducted, remainingStock=$afterStock"
        }
    }
    finally {
        $latestProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
        $deltaToRestore = $initialStock - [int]$latestProd.stock
        if ($deltaToRestore -gt 0) {
            $restored = Invoke-StockRollback -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -OrderNo "STRESS-JMETER-ROLLBACK-$RunTimestamp" -TargetProductId $ProductId -Quantity $deltaToRestore
            $finalProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
            Write-Output "Rollback restored=$restored (delta=$deltaToRestore), finalStock=$($finalProd.stock), finalSales=$($finalProd.sales)"
        }
    }
}

function Invoke-OversellBenchmarkDotNet {
    param([System.Net.Http.HttpClient]$HttpClient)

    $beforeProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
    $initialStock = [int]$beforeProd.stock
    $initialSales = [int]$beforeProd.sales
    $prodStatus = [int]$beforeProd.status
    if ($prodStatus -ne 1) {
        throw "Product ID $ProductId is not on shelf (status=$prodStatus). Choose an on-shelf product."
    }
    $expectedSuccess = [Math]::Min($initialStock, $MaxThreads)

    Write-Output ''
    Write-Output '### Oversell Benchmark (.NET RunspacePool + ManualResetEventSlim barrier; jmeter not found on PATH)'
    Write-Output ''
    Write-Output "Target productId=$ProductId ($($beforeProd.name)), initialStock=$initialStock, initialSales=$initialSales, threads=$MaxThreads"

    $deductUrl = "$ProductDirectUrl/internal/product/stock/deduct"
    $readyLatch = [System.Threading.CountdownEvent]::new($MaxThreads)
    $startBarrier = [System.Threading.ManualResetEventSlim]::new($false)
    $abortState = [int[]]@(0)
    $pool = [runspacefactory]::CreateRunspacePool($MaxThreads, $MaxThreads)
    $pool.Open()
    $handles = New-Object System.Collections.Generic.List[object] $MaxThreads
    $successOrders = New-Object System.Collections.Generic.List[object]
    $unixMs = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()

    $workerScript = {
        param(
            [System.Net.Http.HttpClient]$Client,
            [string]$Url,
            [int]$TargetProductId,
            [int]$WorkerId,
            [string]$RunTag,
            [long]$TsMs,
            [System.Threading.CountdownEvent]$Ready,
            [System.Threading.ManualResetEventSlim]$Barrier,
            [int[]]$AbortFlag
        )
        $orderNo = "STRESS-$RunTag-$WorkerId-$TsMs"
        $payload = ('{{"orderNo":"{0}","items":[{{"productId":{1},"quantity":1}}]}}' -f $orderNo, $TargetProductId)
        $content = [System.Net.Http.StringContent]::new($payload, [System.Text.Encoding]::UTF8, 'application/json')
        $resp = $null
        $httpStatus = 0
        $bizCode = -1
        $errMsg = ''
        $sw = $null
        $codeRegex = [regex]'"code"\s*:\s*(\d+)'
        try {
            [void]$Ready.Signal()
            if (-not $Barrier.Wait(20000)) {
                throw 'Barrier wait timed out before burst release'
            }
            if ($AbortFlag[0] -ne 0) {
                throw 'Burst aborted before sending request'
            }
            $sw = [System.Diagnostics.Stopwatch]::StartNew()
            $resp = $Client.PostAsync($Url, $content).GetAwaiter().GetResult()
            $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            $httpStatus = [int]$resp.StatusCode
            $m = $codeRegex.Match($body)
            if ($m.Success) {
                $bizCode = [int]$m.Groups[1].Value
            } else {
                $errMsg = $body
            }
        }
        catch {
            $errMsg = $_.Exception.Message
        }
        finally {
            if ($sw) { $sw.Stop() }
            if ($resp) { $resp.Dispose() }
            if ($content) { $content.Dispose() }
        }
        $elapsed = if ($sw) { $sw.Elapsed.TotalMilliseconds } else { 0.0 }
        return [PSCustomObject]@{
            WorkerId = $WorkerId
            OrderNo = $orderNo
            HttpStatus = $httpStatus
            BizCode = $bizCode
            ElapsedMs = $elapsed
            Error = $errMsg
        }
    }

    $passed = $false
    $failureReason = ''
    try {
        for ($i = 1; $i -le $MaxThreads; $i++) {
            $ps = [powershell]::Create()
            $ps.RunspacePool = $pool
            [void]$ps.AddScript($workerScript)
            [void]$ps.AddArgument($HttpClient)
            [void]$ps.AddArgument($deductUrl)
            [void]$ps.AddArgument($ProductId)
            [void]$ps.AddArgument($i)
            [void]$ps.AddArgument($RunTimestamp)
            [void]$ps.AddArgument($unixMs)
            [void]$ps.AddArgument($readyLatch)
            [void]$ps.AddArgument($startBarrier)
            [void]$ps.AddArgument($abortState)
            $asyncResult = $ps.BeginInvoke()
            $handles.Add([PSCustomObject]@{ Ps = $ps; Async = $asyncResult })
        }

        if (-not $readyLatch.Wait(30000)) {
            $abortState[0] = 1
            $startBarrier.Set()
            throw "Timed out waiting for all $MaxThreads workers to reach barrier (remaining=$($readyLatch.CurrentCount))."
        }

        $swBurst = [System.Diagnostics.Stopwatch]::StartNew()
        $startBarrier.Set()

        $results = New-Object System.Collections.Generic.List[object] $MaxThreads
        foreach ($h in $handles) {
            $workerOut = $h.Ps.EndInvoke($h.Async)
            foreach ($rec in $workerOut) {
                $results.Add($rec)
            }
        }
        $swBurst.Stop()
        $burstSec = [Math]::Max(0.001, $swBurst.Elapsed.TotalSeconds)

        $insufficientCount = 0
        $unexpectedCount = 0
        $latencies = New-Object System.Collections.Generic.List[double] $results.Count
        $validProtocolCount = 0

        foreach ($r in $results) {
            $latencies.Add([double]$r.ElapsedMs)
            if ($r.HttpStatus -eq 200 -and $r.BizCode -eq 200) {
                $successOrders.Add($r)
                $validProtocolCount++
            } elseif ($r.HttpStatus -eq 200 -and $r.BizCode -eq 2003) {
                $insufficientCount++
                $validProtocolCount++
            } else {
                $unexpectedCount++
                Write-Warning "Unexpected deduct response: worker=$($r.WorkerId) orderNo=$($r.OrderNo) http=$($r.HttpStatus) code=$($r.BizCode) err=$($r.Error)"
            }
        }

        $successCount = $successOrders.Count
        $afterProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
        $remainingStock = [int]$afterProd.stock
        $afterSales = [int]$afterProd.sales

        $passed = (($successCount -eq $expectedSuccess) -and
            ($remainingStock -ge 0) -and
            ($remainingStock -eq ($initialStock - $successCount)) -and
            ($unexpectedCount -eq 0))
        $statusText = if ($passed) { 'PASS' } else { 'FAIL' }

        if (-not $passed) {
            $failureReason = "Oversell check FAILED: expectedSuccess=$expectedSuccess, successCount=$successCount, remainingStock=$remainingStock, initialStock=$initialStock, unexpectedCount=$unexpectedCount"
        }

        Write-Output ''
        Write-Output '| Metric | Value |'
        Write-Output '| --- | ---: |'
        Write-Output "| Initial Stock | $initialStock |"
        Write-Output "| Concurrent Threads | $MaxThreads |"
        Write-Output "| Expected Success | $expectedSuccess |"
        Write-Output "| Actual Success (code=200) | $successCount |"
        Write-Output "| Insufficient Stock (code=2003) | $insufficientCount |"
        Write-Output "| Unexpected / 500 Errors | $unexpectedCount |"
        Write-Output "| Remaining Stock | $remainingStock |"
        Write-Output "| Initial Sales | $initialSales |"
        Write-Output "| After Sales | $afterSales |"
        Write-Output "| Oversell Check | $statusText |"

        Write-Output ''
        Write-Output '| Threads | Endpoint | Total | Success(200/2003) | Error% | Avg(ms) | P95(ms) | P99(ms) | TPS |'
        Write-Output '| ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |'
        Write-Output (Format-MetricsRow -ThreadCount $MaxThreads -Label 'POST /internal/product/stock/deduct' -Latencies $latencies.ToArray() -SuccessCount $validProtocolCount -DurationSec $burstSec)
    }
    finally {
        if (-not $startBarrier.IsSet) {
            $abortState[0] = 1
            $startBarrier.Set()
        }
        foreach ($h in $handles) {
            $h.Ps.Dispose()
        }
        $pool.Close()
        $pool.Dispose()
        $readyLatch.Dispose()
        $startBarrier.Dispose()

        if ($successOrders.Count -gt 0) {
            $rollbackOk = 0
            $rollbackFail = 0
            foreach ($ord in $successOrders) {
                $ok = Invoke-StockRollback -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -OrderNo $ord.OrderNo -TargetProductId $ProductId -Quantity 1
                if ($ok) {
                    $rollbackOk++
                } else {
                    $rollbackFail++
                }
            }
            $restoredProd = Invoke-ProductBatchQuery -HttpClient $HttpClient -BaseUrl $ProductDirectUrl -TargetProductId $ProductId
            Write-Output ''
            Write-Output "Rollback completed: $rollbackOk/$($successOrders.Count) succeeded ($rollbackFail failed). Restored stock=$($restoredProd.stock) (expected $initialStock), sales=$($restoredProd.sales) (expected $initialSales)."
            if ($rollbackFail -gt 0 -or [int]$restoredProd.stock -ne $initialStock) {
                $restoreErr = "Stock restoration mismatch: restored=$($restoredProd.stock), expected=$initialStock, rollbackFail=$rollbackFail"
                if ([string]::IsNullOrEmpty($failureReason)) {
                    $failureReason = $restoreErr
                } else {
                    $failureReason = "$failureReason; $restoreErr"
                }
                $passed = $false
            }
        } else {
            Write-Output ''
            Write-Output 'Rollback skipped: no deductions succeeded.'
        }
    }

    if (-not $passed) {
        throw $failureReason
    }
}

$httpClient = [System.Net.Http.HttpClient]::new()
$httpClient.Timeout = [TimeSpan]::FromSeconds(30)
try {
    $runnerName = if ($JmeterCmd) { "JMeter CLI ($($JmeterCmd.Source))" } else { '.NET RunspacePool + HttpClient' }
    Write-Output "# CloudMall Stress Test Report ($RunTimestamp)"
    Write-Output "- Mode: $Mode | Threads: $($Threads -join ', ') | Loops: $Loops | ProductId: $ProductId"
    Write-Output "- Runner: $runnerName"
    Write-Output "- GatewayUrl: $GatewayUrl | ProductDirectUrl: $ProductDirectUrl"

    if ($Mode -eq 'search' -or $Mode -eq 'all') {
        if ($JmeterCmd) {
            Invoke-SearchBenchmarkJmeter
        } else {
            Invoke-SearchBenchmarkDotNet -HttpClient $httpClient
        }
    }
    if ($Mode -eq 'oversell' -or $Mode -eq 'all') {
        if ($JmeterCmd) {
            Invoke-OversellBenchmarkJmeter -HttpClient $httpClient
        } else {
            Invoke-OversellBenchmarkDotNet -HttpClient $httpClient
        }
    }
}
finally {
    $httpClient.Dispose()
}
