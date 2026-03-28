@echo off
REM ============================================
REM 微服务系统一键启动脚本（适用于 Windows）
REM ============================================

echo ============================================
echo   微服务系统启动脚本 (Windows)
echo ============================================
echo.

REM 项目根目录
set PROJECT_ROOT=%~dp0
set LOG_DIR=%PROJECT_ROOT%logs

REM 创建日志目录
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

REM 检查 Java 环境
where java >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [错误] 未检测到 Java 环境，请先安装 JDK 21+
    pause
    exit /b 1
)

java -version 2>&1 | find "21" >nul
if %ERRORLEVEL% NEQ 0 (
    echo [警告] 建议使用 JDK 21 或更高版本
)

echo [√] Java 环境检查通过
echo.

REM 检查 Nacos 是否运行
:check_nacos
echo [信息] 检查 Nacos Server...
curl -s http://localhost:8848/nacos >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [×] Nacos Server 未运行，请先启动 Nacos！
    echo.
    echo 提示：
    echo   Docker 启动：docker run -d --name nacos -e MODE=standalone -p 8848:8848 nacos/nacos-server:2.3.0
    echo   或访问 https://nacos.io 查看安装指南
    pause
    exit /b 1
)
echo [√] Nacos Server 已运行
echo.

REM 停止所有服务
:stop_services
echo [信息] 正在停止所有服务...
taskkill /F /FI "WINDOWTITLE eq user-service*" 2>nul
taskkill /F /FI "WINDOWTITLE eq order-service*" 2>nul
taskkill /F /FI "WINDOWTITLE eq gateway-service*" 2>nul
timeout /t 3 /nobreak >nul
echo [√] 所有服务已停止
echo.

REM 编译项目
:build_project
echo [信息] 开始编译项目...
cd /d "%PROJECT_ROOT%"

where mvn >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    call mvn clean package -DskipTests -B
    if %ERRORLEVEL% EQU 0 (
        echo [√] 项目编译成功
    ) else (
        echo [×] 项目编译失败
        pause
        exit /b 1
    )
) else (
    echo [跳过] 未检测到 Maven，将使用已编译的 jar 包
)
echo.

REM 启动用户服务
:start_user
echo [信息] 启动 User Service...
cd /d "%PROJECT_ROOT%user-service"

where mvn >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    start "user-service" cmd /k "mvn spring-boot:run"
) else (
    start "user-service" cmd /k "java -jar target\user-service-1.0-SNAPSHOT.jar"
)

echo [√] User Service 已启动
echo     服务端口：8081
echo.
timeout /t 5 /nobreak >nul

REM 启动订单服务
:start_order
echo [信息] 启动 Order Service...
cd /d "%PROJECT_ROOT%order-service"

where mvn >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    start "order-service" cmd /k "mvn spring-boot:run"
) else (
    start "order-service" cmd /k "java -jar target\order-service-1.0-SNAPSHOT.jar"
)

echo [√] Order Service 已启动
echo     服务端口：8082
echo.
timeout /t 10 /nobreak >nul

REM 启动网关服务
:start_gateway
echo [信息] 启动 Gateway Service...
cd /d "%PROJECT_ROOT%gateway-service"

where mvn >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    start "gateway-service" cmd /k "mvn spring-boot:run"
) else (
    start "gateway-service" cmd /k "java -jar target\gateway-service-1.0-SNAPSHOT.jar"
)

echo [√] Gateway Service 已启动
echo     服务端口：9000
echo.

REM 显示完成信息
:show_status
echo ============================================
echo   服务启动完成
echo ============================================
echo.
echo 快速访问链接:
echo   Nacos 控制台：    http://localhost:8848/nacos ^(需独立部署^)
echo   Sentinel 控制台： http://localhost:8080
echo   API 网关入口：    http://localhost:9000
echo.
echo 服务 API:
echo   用户服务：http://localhost:9000/api/user
echo   订单服务：http://localhost:9000/api/order
echo.
echo 日志文件位置：%LOG_DIR%
echo.
echo 按任意键查看进程状态...
pause >nul

tasklist | findstr /i "nacos-server user-service order-service gateway-service"

echo.
echo ============================================
echo 提示：关闭所有服务请运行 stop.bat
echo ============================================
pause
