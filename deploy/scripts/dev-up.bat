@echo off
setlocal
cd /d "%~dp0.."

if not exist ".env" (
    copy /Y ".env.example" ".env" >nul
    echo [init] Created .env from .env.example (dev defaults)
)

docker info >nul 2>&1
if errorlevel 1 (
    echo [error] Docker is not running. Please start Docker Desktop first.
    exit /b 1
)

echo [1/2] Starting MySQL / Redis / SeaweedFS...
docker compose -f docker-compose.dev.yml up -d
if errorlevel 1 (
    echo [error] docker compose up failed.
    exit /b 1
)

echo [2/2] Container status:
docker compose -f docker-compose.dev.yml ps

set MYSQL_PORT=3306
set REDIS_PORT=6379
set S3_PORT=8333
set S3_UI_PORT=9333
set FILER_PORT=8888
for /f "usebackq tokens=1,2 delims==" %%a in (".env") do (
    if "%%a"=="MYSQL_PORT" set MYSQL_PORT=%%b
    if "%%a"=="REDIS_PORT" set REDIS_PORT=%%b
    if "%%a"=="S3_PORT" set S3_PORT=%%b
    if "%%a"=="S3_UI_PORT" set S3_UI_PORT=%%b
    if "%%a"=="FILER_PORT" set FILER_PORT=%%b
)

echo.
echo Dev dependencies are up:
echo   MySQL  127.0.0.1:%MYSQL_PORT%   database: yunshu_zhixue
echo   Redis  127.0.0.1:%REDIS_PORT%
echo   SeaweedFS  S3 http://127.0.0.1:%S3_PORT%   Master UI http://127.0.0.1:%S3_UI_PORT%   Filer http://127.0.0.1:%FILER_PORT%
echo.
echo Credentials: deploy\.env
echo Logs: docker compose -f deploy\docker-compose.dev.yml logs -f
endlocal