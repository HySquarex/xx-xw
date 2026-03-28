@echo off
REM ============================================
REM 快速启动 Nacos (Docker 方式 - Windows)
REM ============================================

echo ============================================
echo   启动 Nacos Server
echo ============================================
echo.

REM 检查 Docker 是否安装
where docker >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [错误] 未检测到 Docker，请先安装 Docker
    pause
    exit /b 1
)

REM 检查 Nacos 是否已在运行
curl -s http://localhost:8848/nacos >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo [√] Nacos Server 已经在运行
    echo     访问地址：http://localhost:8848/nacos
    echo     账号密码：nacos/nacos
    pause
    exit /b 0
)

REM 停止并删除旧的 Nacos 容器
echo [信息] 正在清理旧的 Nacos 容器...
docker rm -f nacos >nul 2>&1

REM 启动 Nacos
echo [信息] 正在启动 Nacos Server...
docker run -d ^
  --name nacos ^
  -e MODE=standalone ^
  -e SPRING_DATASOURCE_PLATFORM=mysql ^
  -e MYSQL_SERVICE_HOST=localhost ^
  -e MYSQL_SERVICE_PORT=3306 ^
  -e MYSQL_SERVICE_DB_NAME=nacos_config ^
  -e MYSQL_SERVICE_USER=root ^
  -e MYSQL_SERVICE_PASSWORD=root ^
  -p 8848:8848 ^
  -p 9848:9848 ^
  nacos/nacos-server:2.3.0

REM 等待 Nacos 启动
echo [信息] 等待 Nacos 启动...
timeout /t 15 /nobreak >nul

curl -s http://localhost:8848/nacos >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo.
    echo ============================================
    echo   [√] Nacos Server 启动成功!
    echo ============================================
    echo.
    echo   访问地址：http://localhost:8848/nacos
    echo   账号密码：nacos/nacos
    echo.
    echo   查看日志：docker logs -f nacos
    echo   停止服务：docker stop nacos
    echo.
) else (
    echo.
    echo [×] Nacos 可能还未完全启动，请稍后重试
    echo   查看日志命令：docker logs -f nacos
    echo.
)

pause
