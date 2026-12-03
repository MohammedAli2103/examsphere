# ExamSphere Quick-Start Launcher (Windows PowerShell)
$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot

Write-Host "Checking Docker Desktop engine..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Docker Desktop is not running. Please open Docker Desktop, wait for 'Engine running', and re-run this script." -ForegroundColor Red
    exit 1
}

Write-Host "Starting PostgreSQL container (examsphere-postgres)..." -ForegroundColor Cyan
docker compose up -d postgres

Write-Host "Waiting for PostgreSQL to become ready on port 5432..." -ForegroundColor Cyan
$ready = $false
for ($i = 0; $i -lt 20; $i++) {
    docker exec examsphere-postgres pg_isready -U examsphere_user -d examsphere *> $null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
    Start-Sleep -Seconds 1
}

if (-not $ready) {
    Write-Host "ERROR: PostgreSQL did not become ready in time. Run 'docker compose logs postgres' to inspect." -ForegroundColor Red
    exit 1
}

$env:EXAMSPHERE_DB_URL = "jdbc:postgresql://localhost:5432/examsphere"
$env:EXAMSPHERE_DB_USER = "examsphere_user"
$env:EXAMSPHERE_DB_PASSWORD = "examsphere_dev_pass"

Write-Host "Starting ExamSphere on http://localhost:8085/login ..." -ForegroundColor Green
.\mvnw.cmd spring-boot:run
