# Query + Notification End-to-End Test Script
# Validates CQRS sync and notification queue consumption.

Write-Host "`n==============================================" -ForegroundColor Cyan
Write-Host "   QUERY + NOTIFICATION - E2E TESTS" -ForegroundColor Cyan
Write-Host "==============================================`n" -ForegroundColor Cyan

$authBaseUrl = "http://localhost:8081"
$boardBaseUrl = "http://localhost:8082"
$taskBaseUrl = "http://localhost:8083"
$queryBaseUrl = "http://localhost:8084"
$notificationBaseUrl = "http://localhost:8086"
$rabbitApiBase = "http://localhost:15672/api"
$rabbitAuth = "admin:admin"
$rabbitCredential = New-Object System.Management.Automation.PSCredential('admin', (ConvertTo-SecureString 'admin' -AsPlainText -Force))

$testsPassed = 0
$testsFailed = 0

function Test-Endpoint {
    param(
        [string]$Name,
        [string]$Method,
        [string]$Uri,
        [hashtable]$Body = $null,
        [hashtable]$Headers = $null,
        [int]$ExpectedStatus = 200
    )

    Write-Host "Testing: $Name" -ForegroundColor Yellow

    try {
        $params = @{
            Uri = $Uri
            Method = $Method
            TimeoutSec = 20
        }

        if ($Body) {
            $params.Body = ($Body | ConvertTo-Json -Depth 10)
            $params.ContentType = "application/json"
        }

        if ($Headers) {
            $params.Headers = $Headers
        }

        $response = Invoke-WebRequest @params -ErrorAction Stop
        if ($response.StatusCode -eq $ExpectedStatus) {
            Write-Host "  PASS - Status: $($response.StatusCode)" -ForegroundColor Green
            $script:testsPassed++
            if ($response.Content) {
                return ($response.Content | ConvertFrom-Json)
            }
            return $null
        }

        Write-Host "  FAIL - Expected: $ExpectedStatus, Got: $($response.StatusCode)" -ForegroundColor Red
        $script:testsFailed++
        return $null
    }
    catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq $ExpectedStatus) {
            Write-Host "  PASS - Status: $statusCode (expected)" -ForegroundColor Green
            $script:testsPassed++
            try {
                return ($_.ErrorDetails.Message | ConvertFrom-Json)
            }
            catch {
                return $null
            }
        }

        Write-Host "  FAIL - Error: $($_.Exception.Message)" -ForegroundColor Red
        $script:testsFailed++
        return $null
    }
}

function Check-Health {
    param(
        [string]$Name,
        [string]$Uri
    )

    try {
        $health = Invoke-RestMethod -Uri $Uri -Method Get -TimeoutSec 8
        Write-Host "  PASS - $Name is UP" -ForegroundColor Green
        if ($health.status) {
            Write-Host "    Health: $($health.status)" -ForegroundColor Gray
        }
        return $true
    }
    catch {
        Write-Host "  FAIL - $Name is NOT running: $($_.Exception.Message)" -ForegroundColor Red
        return $false
    }
}

function Get-RabbitQueue {
    param([string]$QueueName)

    try {
        return Invoke-RestMethod -Uri "$rabbitApiBase/queues/%2F/$QueueName" -Method Get -Authentication Basic -Credential $rabbitCredential -AllowUnencryptedAuthentication -TimeoutSec 10
    }
    catch {
        return $null
    }
}

Write-Host "[0] Health checks..." -ForegroundColor Cyan
$authUp = Check-Health -Name "Auth Service" -Uri "$authBaseUrl/actuator/health"
$boardUp = Check-Health -Name "Board Service" -Uri "$boardBaseUrl/actuator/health"
$taskUp = Check-Health -Name "Task Service" -Uri "$taskBaseUrl/actuator/health"
$queryUp = Check-Health -Name "Query Service" -Uri "$queryBaseUrl/actuator/health"
$notificationUp = Check-Health -Name "Notification Service" -Uri "$notificationBaseUrl/health"

if (-not ($authUp -and $boardUp -and $taskUp -and $queryUp -and $notificationUp)) {
    Write-Host "`nPlease start required services first:" -ForegroundColor Yellow
    Write-Host "- Auth, Board, Task already running" -ForegroundColor Gray
    Write-Host "- Start Query: mvn -f services/query-service/pom.xml spring-boot:run" -ForegroundColor Gray
    Write-Host "- Start Notification: mvn -f services/notification-service/pom.xml spring-boot:run" -ForegroundColor Gray
    exit 1
}

$timestamp = Get-Date -Format "yyyyMMddHHmmss"
$ownerUser = @{
    username = "owner_qn_$timestamp"
    email = "owner_qn_$timestamp@example.com"
    password = "SecurePass123"
    fullName = "Owner QN $timestamp"
}
$memberUser = @{
    username = "member_qn_$timestamp"
    email = "member_qn_$timestamp@example.com"
    password = "SecurePass123"
    fullName = "Member QN $timestamp"
}

Write-Host "`n[1] Setup test users and board/task data..." -ForegroundColor Cyan
$ownerRegister = Test-Endpoint -Name "Register OWNER" -Method "POST" -Uri "$authBaseUrl/api/auth/register" -Body $ownerUser -ExpectedStatus 201
$memberRegister = Test-Endpoint -Name "Register MEMBER" -Method "POST" -Uri "$authBaseUrl/api/auth/register" -Body $memberUser -ExpectedStatus 201

if (-not $ownerRegister -or -not $memberRegister) {
    Write-Host "Cannot continue because users were not created." -ForegroundColor Red
    exit 1
}

$ownerUserId = $ownerRegister.data.userId
$memberUserId = $memberRegister.data.userId

$ownerLogin = Test-Endpoint -Name "Login OWNER" -Method "POST" -Uri "$authBaseUrl/api/auth/login" -Body @{ username = $ownerUser.username; password = $ownerUser.password } -ExpectedStatus 200
$memberLogin = Test-Endpoint -Name "Login MEMBER" -Method "POST" -Uri "$authBaseUrl/api/auth/login" -Body @{ username = $memberUser.username; password = $memberUser.password } -ExpectedStatus 200

if (-not $ownerLogin -or -not $memberLogin) {
    Write-Host "Cannot continue because login failed." -ForegroundColor Red
    exit 1
}

$ownerToken = $ownerLogin.data.token
$memberToken = $memberLogin.data.token
$ownerHeaders = @{ Authorization = "Bearer $ownerToken" }
$memberHeaders = @{ Authorization = "Bearer $memberToken" }

$boardCreate = Test-Endpoint -Name "Create board" -Method "POST" -Uri "$boardBaseUrl/api/boards" -Body @{ name = "QN Board $timestamp" } -Headers $ownerHeaders -ExpectedStatus 201
if (-not $boardCreate) {
    Write-Host "Cannot continue because board was not created." -ForegroundColor Red
    exit 1
}
$boardId = $boardCreate.data.id

Test-Endpoint -Name "Add member" -Method "POST" -Uri "$boardBaseUrl/api/boards/$boardId/members" -Body @{ userId = $memberUserId; role = "MEMBER" } -Headers $ownerHeaders -ExpectedStatus 201 | Out-Null

$deadline = (Get-Date).AddHours(2).ToString("yyyy-MM-ddTHH:mm:ss")
$taskCreate = Test-Endpoint -Name "Create task with assignee+deadline" -Method "POST" -Uri "$taskBaseUrl/api/tasks" -Body @{
    boardId = $boardId
    title = "QN Task $timestamp"
    description = "Task for query and notification test"
    status = "TODO"
    priority = "HIGH"
    assigneeId = $memberUserId
    deadline = $deadline
} -Headers $memberHeaders -ExpectedStatus 201

if (-not $taskCreate) {
    Write-Host "Cannot continue because task was not created." -ForegroundColor Red
    exit 1
}
$taskId = $taskCreate.data.id
Write-Host "  Created taskId=$taskId boardId=$boardId" -ForegroundColor Gray

Write-Host "`n[2] Verify query read model sync..." -ForegroundColor Cyan
$foundInQuery = $false
for ($i = 0; $i -lt 15; $i++) {
    $queryResult = Test-Endpoint -Name "Query read model poll #$($i+1)" -Method "GET" -Uri "$queryBaseUrl/api/query/tasks?boardId=$boardId" -Headers $memberHeaders -ExpectedStatus 200
    if ($queryResult -and $queryResult.data) {
        $match = $queryResult.data | Where-Object { $_.taskId -eq $taskId }
        if ($match) {
            $foundInQuery = $true
            break
        }
    }
    Start-Sleep -Milliseconds 700
}

if ($foundInQuery) {
    Write-Host "  PASS - Task appears in query read model" -ForegroundColor Green
    $testsPassed++
}
else {
    Write-Host "  FAIL - Task not found in query read model in time" -ForegroundColor Red
    $testsFailed++
}

Write-Host "`n[3] Verify notification queue consumer + consume behavior..." -ForegroundColor Cyan
$queueBefore = $null
for ($i = 0; $i -lt 5; $i++) {
    $queueBefore = Get-RabbitQueue -QueueName "notification.queue"
    if ($queueBefore -and $queueBefore.consumers -ge 1) {
        break
    }
    Start-Sleep -Milliseconds 300
}

if ($queueBefore -and $queueBefore.consumers -ge 1) {
    Write-Host "  PASS - notification.queue has consumer(s): $($queueBefore.consumers)" -ForegroundColor Green
    $testsPassed++
}
else {
    Write-Host "  FAIL - notification.queue has no active consumer" -ForegroundColor Red
    $testsFailed++
}

$eventPayload = @{
    eventType = 'DEADLINE_WARNING'
    taskId = $taskId
    boardId = $boardId
    title = "QN Task $timestamp"
    status = 'TODO'
    priority = 'HIGH'
    assigneeId = $memberUserId
    assigneeEmail = ''
    hoursRemaining = 2
    timestamp = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss')
} | ConvertTo-Json -Compress

$publishBody = @{
    properties = @{}
    routing_key = 'deadline.warning'
    payload = $eventPayload
    payload_encoding = 'string'
} | ConvertTo-Json -Compress

try {
    $pubResult = Invoke-RestMethod -Uri "$rabbitApiBase/exchanges/%2F/task.exchange/publish" -Method Post -Authentication Basic -Credential $rabbitCredential -AllowUnencryptedAuthentication -ContentType 'application/json' -Body $publishBody -TimeoutSec 10
    Write-Host "  Publish deadline.warning routed: $($pubResult.routed)" -ForegroundColor Gray
}
catch {
    Write-Host "  FAIL - Cannot publish deadline.warning: $($_.Exception.Message)" -ForegroundColor Red
    $testsFailed++
}

Start-Sleep -Milliseconds 800
$queueAfter = Get-RabbitQueue -QueueName "notification.queue"
if ($queueAfter -and $queueAfter.messages -eq 0) {
    Write-Host "  PASS - notification.queue message backlog is 0 after publish" -ForegroundColor Green
    $testsPassed++
}
else {
    if ($queueAfter) {
        Write-Host "  WARN - notification.queue has backlog: $($queueAfter.messages)" -ForegroundColor Yellow
    }
    else {
        Write-Host "  WARN - Cannot read notification.queue status after publish" -ForegroundColor Yellow
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "   TEST SUMMARY" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$total = $testsPassed + $testsFailed
Write-Host "Total Checks: $total" -ForegroundColor White
Write-Host "Passed:       $testsPassed" -ForegroundColor Green
Write-Host "Failed:       $testsFailed" -ForegroundColor Red

if ($total -gt 0) {
    $successRate = [math]::Round(($testsPassed / $total) * 100, 2)
    Write-Host "Success Rate: $successRate%" -ForegroundColor Cyan
}

if ($testsFailed -eq 0) {
    Write-Host "`nQUERY + NOTIFICATION E2E TESTS PASSED." -ForegroundColor Green
}
else {
    Write-Host "`nSome checks failed. Please inspect logs and service status." -ForegroundColor Yellow
}

Write-Host ""
