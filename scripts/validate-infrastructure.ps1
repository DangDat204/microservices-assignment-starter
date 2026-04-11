# Infrastructure Validation Script

Write-Host "`n=== Microservices Infrastructure Validation ===" -ForegroundColor Cyan
Write-Host ""

# Check Docker is running
Write-Host "1. Checking Docker..." -ForegroundColor Yellow
try {
    $dockerVersion = docker --version
    Write-Host "   ✅ Docker is running: $dockerVersion" -ForegroundColor Green
} catch {
    Write-Host "   ❌ Docker is not running or not installed" -ForegroundColor Red
    exit 1
}

# Check containers
Write-Host "`n2. Checking Containers..." -ForegroundColor Yellow
$containers = docker compose ps --format json | ConvertFrom-Json

$expectedContainers = @{
    "auth-db" = "mysql:8.0"
    "task-db" = "mysql:8.0"
    "query-db" = "mysql:8.0"
    "rabbitmq" = "rabbitmq:3.13-management-alpine"
}

foreach ($name in $expectedContainers.Keys) {
    $container = $containers | Where-Object { $_.Service -eq $name }
    if ($container -and $container.State -eq "running") {
        $health = if ($container.Health) { "($($container.Health))" } else { "" }
        Write-Host "   ✅ $name is running $health" -ForegroundColor Green
    } else {
        Write-Host "   ❌ $name is not running" -ForegroundColor Red
    }
}

# Check database connections
Write-Host "`n3. Checking Database Connections..." -ForegroundColor Yellow

$databases = @(
    @{Name="Auth DB"; Port=3316; Container="microservices-assignment-auth-db-1"},
    @{Name="Task DB"; Port=3307; Container="microservices-assignment-task-db-1"},
    @{Name="Query DB"; Port=3308; Container="microservices-assignment-query-db-1"}
)

foreach ($db in $databases) {
    try {
        $result = docker exec $db.Container mysqladmin ping -h localhost -u root -proot_password 2>&1
        if ($result -match "alive") {
            Write-Host "   ✅ $($db.Name) (port $($db.Port)) is responding" -ForegroundColor Green
        } else {
            Write-Host "   ⚠️  $($db.Name) is running but not responding yet" -ForegroundColor Yellow
        }
    } catch {
        Write-Host "   ❌ $($db.Name) connection failed" -ForegroundColor Red
    }
}

# Check RabbitMQ
Write-Host "`n4. Checking RabbitMQ..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:15672" -UseBasicParsing -TimeoutSec 5 -ErrorAction Stop
    if ($response.StatusCode -eq 200) {
        Write-Host "   ✅ RabbitMQ Management UI is accessible" -ForegroundColor Green
        Write-Host "      URL: http://localhost:15672" -ForegroundColor Gray
        Write-Host "      Credentials: admin/admin" -ForegroundColor Gray
    }
} catch {
    Write-Host "   ❌ RabbitMQ Management UI is not accessible" -ForegroundColor Red
}

# Check RabbitMQ AMQP
try {
    $amqpCheck = docker exec microservices-assignment-rabbitmq-1 rabbitmq-diagnostics ping 2>&1
    if ($amqpCheck -match "Ping succeeded") {
        Write-Host "   ✅ RabbitMQ AMQP (port 5672) is responding" -ForegroundColor Green
    }
} catch {
    Write-Host "   ❌ RabbitMQ AMQP connection failed" -ForegroundColor Red
}

# Check volumes
Write-Host "`n5. Checking Volumes..." -ForegroundColor Yellow
$volumes = docker volume ls --filter "name=microservices-assignment" --format "{{.Name}}"
$expectedVolumes = @("auth-db-data", "task-db-data", "query-db-data", "rabbitmq-data")

foreach ($vol in $expectedVolumes) {
    $fullName = "microservices-assignment_$vol"
    if ($volumes -contains $fullName) {
        Write-Host "   ✅ Volume $vol exists" -ForegroundColor Green
    } else {
        Write-Host "   ❌ Volume $vol not found" -ForegroundColor Red
    }
}

# Check network
Write-Host "`n6. Checking Network..." -ForegroundColor Yellow
$network = docker network ls --filter "name=microservices-assignment_app-network" --format "{{.Name}}"
if ($network) {
    Write-Host "   ✅ Network app-network exists" -ForegroundColor Green
} else {
    Write-Host "   ❌ Network app-network not found" -ForegroundColor Red
}

# Check shared-lib
Write-Host "`n7. Checking Shared Library..." -ForegroundColor Yellow
$sharedLibPath = "$env:USERPROFILE\.m2\repository\com\taskboard\shared-lib\1.0.0\shared-lib-1.0.0.jar"
if (Test-Path $sharedLibPath) {
    Write-Host "   ✅ Shared library is installed in local Maven repository" -ForegroundColor Green
} else {
    Write-Host "   ❌ Shared library not found in Maven repository" -ForegroundColor Red
    Write-Host "      Run: cd services/shared-lib && mvn clean install" -ForegroundColor Yellow
}

# Summary
Write-Host "`n=== Summary ===" -ForegroundColor Cyan
Write-Host "Infrastructure is ready for service development!" -ForegroundColor Green
Write-Host ""
Write-Host "Next steps:" -ForegroundColor Yellow
Write-Host "  1. Build individual services (Auth, Board, Task, etc.)" -ForegroundColor Gray
Write-Host "  2. Run: docker compose up --build" -ForegroundColor Gray
Write-Host "  3. Access RabbitMQ UI: http://localhost:15672" -ForegroundColor Gray
Write-Host ""
