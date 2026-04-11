# Task Service End-to-End Test Script
# This script sets up test users + board, then validates task flows and authorization.

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "   TASK SERVICE - FUNCTIONAL TESTS" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$authBaseUrl = "http://localhost:8081"
$boardBaseUrl = "http://localhost:8082"
$taskBaseUrl = "http://localhost:8083"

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
            TimeoutSec = 15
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
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq $ExpectedStatus) {
            Write-Host "  PASS - Status: $statusCode (expected)" -ForegroundColor Green
            $script:testsPassed++
            try {
                return ($_.ErrorDetails.Message | ConvertFrom-Json)
            } catch {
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
        if ($health.components -and $health.components.db) {
            Write-Host "    DB: $($health.components.db.status)" -ForegroundColor Gray
        }
        return $true
    } catch {
        Write-Host "  FAIL - $Name is NOT running: $($_.Exception.Message)" -ForegroundColor Red
        return $false
    }
}

Write-Host "[0] Health checks..." -ForegroundColor Cyan
$authUp = Check-Health -Name "Auth Service" -Uri "$authBaseUrl/actuator/health"
$boardUp = Check-Health -Name "Board Service" -Uri "$boardBaseUrl/actuator/health"
$taskUp = Check-Health -Name "Task Service" -Uri "$taskBaseUrl/actuator/health"

if (-not ($authUp -and $boardUp -and $taskUp)) {
    Write-Host "`nPlease start required services first:" -ForegroundColor Yellow
    Write-Host "docker compose up -d --build auth-db task-db rabbitmq auth-service board-service task-service" -ForegroundColor Gray
    exit 1
}

$timestamp = Get-Date -Format "yyyyMMddHHmmss"
$ownerUser = @{
    username = "owner_$timestamp"
    email = "owner_$timestamp@example.com"
    password = "SecurePass123"
    fullName = "Owner $timestamp"
}
$memberUser = @{
    username = "member_$timestamp"
    email = "member_$timestamp@example.com"
    password = "SecurePass123"
    fullName = "Member $timestamp"
}

Write-Host "`n[1] Create owner/member users (Auth Service)..." -ForegroundColor Cyan
$ownerRegister = Test-Endpoint -Name "Register OWNER" -Method "POST" -Uri "$authBaseUrl/api/auth/register" -Body $ownerUser -ExpectedStatus 201
$memberRegister = Test-Endpoint -Name "Register MEMBER" -Method "POST" -Uri "$authBaseUrl/api/auth/register" -Body $memberUser -ExpectedStatus 201

if (-not $ownerRegister -or -not $memberRegister) {
    Write-Host "Cannot continue because test users were not created." -ForegroundColor Red
    exit 1
}

$ownerUserId = $ownerRegister.data.userId
$memberUserId = $memberRegister.data.userId

$ownerLoginBody = @{ username = $ownerUser.username; password = $ownerUser.password }
$memberLoginBody = @{ username = $memberUser.username; password = $memberUser.password }

$ownerLogin = Test-Endpoint -Name "Login OWNER" -Method "POST" -Uri "$authBaseUrl/api/auth/login" -Body $ownerLoginBody -ExpectedStatus 200
$memberLogin = Test-Endpoint -Name "Login MEMBER" -Method "POST" -Uri "$authBaseUrl/api/auth/login" -Body $memberLoginBody -ExpectedStatus 200

if (-not $ownerLogin -or -not $memberLogin) {
    Write-Host "Cannot continue because login failed." -ForegroundColor Red
    exit 1
}

$ownerToken = $ownerLogin.data.token
$memberToken = $memberLogin.data.token
$ownerHeaders = @{ Authorization = "Bearer $ownerToken" }
$memberHeaders = @{ Authorization = "Bearer $memberToken" }

Write-Host "`n[2] Create board + add member (Board Service)..." -ForegroundColor Cyan
$createBoardBody = @{ name = "Task Test Board $timestamp" }
$boardCreate = Test-Endpoint -Name "Create board as OWNER" -Method "POST" -Uri "$boardBaseUrl/api/boards" -Body $createBoardBody -Headers $ownerHeaders -ExpectedStatus 201

if (-not $boardCreate) {
    Write-Host "Cannot continue because board was not created." -ForegroundColor Red
    exit 1
}

$boardId = $boardCreate.data.id
Write-Host "  Board ID: $boardId" -ForegroundColor Gray

$addMemberBody = @{ userId = $memberUserId; role = "MEMBER" }
Test-Endpoint -Name "Add MEMBER to board" -Method "POST" -Uri "$boardBaseUrl/api/boards/$boardId/members" -Body $addMemberBody -Headers $ownerHeaders -ExpectedStatus 201 | Out-Null

Write-Host "`n[3] Task CRUD + status + comments (Task Service)..." -ForegroundColor Cyan
$createTaskBody = @{
    boardId = $boardId
    title = "Initial Task $timestamp"
    description = "Created from automated test"
    status = "TODO"
    priority = "HIGH"
    assigneeId = $memberUserId
}
$taskCreate = Test-Endpoint -Name "Create task as MEMBER" -Method "POST" -Uri "$taskBaseUrl/api/tasks" -Body $createTaskBody -Headers $memberHeaders -ExpectedStatus 201

if (-not $taskCreate) {
    Write-Host "Cannot continue because task was not created." -ForegroundColor Red
    exit 1
}

$taskId = $taskCreate.data.id
Write-Host "  Task ID: $taskId" -ForegroundColor Gray

Test-Endpoint -Name "List tasks by board" -Method "GET" -Uri "$taskBaseUrl/api/tasks?boardId=$boardId" -Headers $memberHeaders -ExpectedStatus 200 | Out-Null
Test-Endpoint -Name "Get task detail" -Method "GET" -Uri "$taskBaseUrl/api/tasks/$taskId" -Headers $memberHeaders -ExpectedStatus 200 | Out-Null

$updateTaskBody = @{
    title = "Updated Task $timestamp"
    description = "Updated description"
    status = "IN_PROGRESS"
    priority = "MEDIUM"
    assigneeId = $ownerUserId
}
Test-Endpoint -Name "Update task" -Method "PUT" -Uri "$taskBaseUrl/api/tasks/$taskId" -Body $updateTaskBody -Headers $memberHeaders -ExpectedStatus 200 | Out-Null

$statusBody = @{ status = "DONE" }
Test-Endpoint -Name "Update task status" -Method "PATCH" -Uri "$taskBaseUrl/api/tasks/$taskId/status" -Body $statusBody -Headers $memberHeaders -ExpectedStatus 200 | Out-Null

$addCommentBody = @{ content = "Looks good from member" }
Test-Endpoint -Name "Add comment" -Method "POST" -Uri "$taskBaseUrl/api/tasks/$taskId/comments" -Body $addCommentBody -Headers $memberHeaders -ExpectedStatus 201 | Out-Null

Test-Endpoint -Name "List comments" -Method "GET" -Uri "$taskBaseUrl/api/tasks/$taskId/comments" -Headers $ownerHeaders -ExpectedStatus 200 | Out-Null

Write-Host "`n[4] Authorization checks..." -ForegroundColor Cyan
Test-Endpoint -Name "Delete task as MEMBER (should fail)" -Method "DELETE" -Uri "$taskBaseUrl/api/tasks/$taskId" -Headers $memberHeaders -ExpectedStatus 403 | Out-Null
Test-Endpoint -Name "Delete task as OWNER (should pass)" -Method "DELETE" -Uri "$taskBaseUrl/api/tasks/$taskId" -Headers $ownerHeaders -ExpectedStatus 200 | Out-Null
Test-Endpoint -Name "Get deleted task (should be 404)" -Method "GET" -Uri "$taskBaseUrl/api/tasks/$taskId" -Headers $ownerHeaders -ExpectedStatus 404 | Out-Null

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "   TEST SUMMARY" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$total = $testsPassed + $testsFailed
Write-Host "Total Tests: $total" -ForegroundColor White
Write-Host "Passed:      $testsPassed" -ForegroundColor Green
Write-Host "Failed:      $testsFailed" -ForegroundColor Red

if ($total -gt 0) {
    $successRate = [math]::Round(($testsPassed / $total) * 100, 2)
    Write-Host "Success Rate: $successRate%" -ForegroundColor Cyan
}

if ($testsFailed -eq 0) {
    Write-Host "`nALL TASK TESTS PASSED." -ForegroundColor Green
} else {
    Write-Host "`nSome tests failed. Check logs above." -ForegroundColor Yellow
}

Write-Host ""
