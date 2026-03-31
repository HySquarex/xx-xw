#!/bin/bash

# ============================================
# 微服务系统一键启动脚本（适用于 Linux/Mac）
# ============================================

echo "============================================"
echo "  微服务系统启动脚本"
echo "============================================"
echo ""

# 设置颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 项目根目录
PROJECT_ROOT="$(cd "$(dirname "$0")" && pwd)"
LOG_DIR="${PROJECT_ROOT}/logs"

# 创建日志目录
mkdir -p ${LOG_DIR}

# 检查 Java 环境
check_java() {
    if ! command -v java &> /dev/null; then
        echo -e "${RED}错误：未检测到 Java 环境，请先安装 JDK 21+${NC}"
        exit 1
    fi
    
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -lt 21 ]; then
        echo -e "${RED}错误：需要 JDK 21 或更高版本，当前版本：$JAVA_VERSION${NC}"
        exit 1
    fi
    
    echo -e "${GREEN}✓ Java 环境检查通过 (JDK $JAVA_VERSION)${NC}"
}

# 检查 Maven 环境
check_maven() {
    if ! command -v mvn &> /dev/null; then
        echo -e "${YELLOW}警告：未检测到 Maven，将使用已编译的 jar 包启动${NC}"
        return 1
    fi
    echo -e "${GREEN}✓ Maven 环境存在${NC}"
    return 0
}

# 停止所有服务
stop_all() {
    echo ""
    echo -e "${YELLOW}正在停止所有服务...${NC}"
    
    # 查找并终止 Java 进程
    pkill -f "user-service" 2>/dev/null
    pkill -f "order-service" 2>/dev/null
    pkill -f "gateway-service" 2>/dev/null
    
    sleep 2
    echo -e "${GREEN}✓ 所有服务已停止${NC}"
}

# 编译项目
build_project() {
    echo ""
    echo -e "${YELLOW}开始编译项目...${NC}"
    
    cd ${PROJECT_ROOT}
    
    if check_maven; then
        mvn clean package -DskipTests -B
        if [ $? -eq 0 ]; then
            echo -e "${GREEN}✓ 项目编译成功${NC}"
        else
            echo -e "${RED}✗ 项目编译失败${NC}"
            exit 1
        fi
    else
        echo -e "${YELLOW}跳过编译，使用已有 jar 包${NC}"
    fi
}

# 检查 Nacos 是否运行
check_nacos() {
    echo ""
    echo -e "${YELLOW}检查 Nacos Server...${NC}"
    
    if curl -s http://localhost:8848/nacos > /dev/null 2>&1; then
        echo -e "${GREEN}✓ Nacos Server 已运行${NC}"
    else
        echo -e "${RED}✗ Nacos Server 未运行，请先启动 Nacos！${NC}"
        echo -e "${YELLOW}提示：${NC}"
        echo -e "  Docker 启动：docker run -d --name nacos -e MODE=standalone -p 8848:8848 nacos/nacos-server:2.3.0"
        echo -e "  或访问 https://nacos.io 查看安装指南"
        exit 1
    fi
}

# 启动 Nacos Server
start_nacos() {
    echo ""
    echo -e "${YELLOW}启动 Nacos Server...${NC}"
    
    cd ${PROJECT_ROOT}/nacos-server
    
    if check_maven; then
        nohup mvn spring-boot:run > ${LOG_DIR}/nacos.log 2>&1 &
    else
        nohup java -jar target/nacos-server-1.0-SNAPSHOT.jar > ${LOG_DIR}/nacos.log 2>&1 &
    fi
    
    NACOS_PID=$!
    echo -e "${GREEN}✓ Nacos Server 已启动 (PID: $NACOS_PID)${NC}"
    echo -e "${GREEN}  访问地址：http://localhost:8848/nacos${NC}"
    echo -e "${GREEN}  账号密码：nacos/nacos${NC}"
}

# 启动用户服务
start_user_service() {
    echo ""
    echo -e "${YELLOW}启动 User Service...${NC}"
    
    cd ${PROJECT_ROOT}/user-service/user-server-web

    # 等待 Nacos 启动
    sleep 5
    
    if check_maven; then
        nohup mvn spring-boot:run > ${LOG_DIR}/user-service.log 2>&1 &
    else
        nohup java -jar target/user-server-web-1.0-SNAPSHOT.jar > ${LOG_DIR}/user-service.log 2>&1 &
    fi
    
    USER_PID=$!
    echo -e "${GREEN}✓ User Service 已启动 (PID: $USER_PID)${NC}"
    echo -e "${GREEN}  服务端口：8081${NC}"
}

# 启动订单服务
start_order_service() {
    echo ""
    echo -e "${YELLOW}启动 Order Service...${NC}"
    
    cd ${PROJECT_ROOT}/order-service/order-service-web

    # 等待 Nacos 启动
    sleep 5
    
    if check_maven; then
        nohup mvn spring-boot:run > ${LOG_DIR}/order-service.log 2>&1 &
    else
        nohup java -jar target/order-service-web-1.0-SNAPSHOT.jar > ${LOG_DIR}/order-service.log 2>&1 &
    fi
    
    ORDER_PID=$!
    echo -e "${GREEN}✓ Order Service 已启动 (PID: $ORDER_PID)${NC}"
    echo -e "${GREEN}  服务端口：8082${NC}"
}

# 启动网关服务
start_gateway() {
    echo ""
    echo -e "${YELLOW}启动 Gateway Service...${NC}"
    
    cd ${PROJECT_ROOT}/gateway-service
    
    # 等待其他服务启动
    sleep 10
    
    if check_maven; then
        nohup mvn spring-boot:run > ${LOG_DIR}/gateway.log 2>&1 &
    else
        nohup java -jar target/gateway-service-1.0-SNAPSHOT.jar > ${LOG_DIR}/gateway.log 2>&1 &
    fi
    
    GATEWAY_PID=$!
    echo -e "${GREEN}✓ Gateway Service 已启动 (PID: $GATEWAY_PID)${NC}"
    echo -e "${GREEN}  服务端口：9000${NC}"
}

# 显示服务状态
show_status() {
    echo ""
    echo "============================================"
    echo "  服务启动状态"
    echo "============================================"
    echo ""
    
    # 检查各个服务的进程
    services=("nacos-server" "user-service" "order-service" "gateway-service")
    ports=(8848 8081 8082 9000)
    
    for i in "${!services[@]}"; do
        service=${services[$i]}
        port=${ports[$i]}
        
        if lsof -Pi :$port -sTCP:LISTEN -t >/dev/null 2>&1 ; then
            echo -e "${GREEN}✓ ${service} 运行中 (端口口的：$port)${NC}"
        else
            echo -e "${RED}✗ ${service} 未启动 (端口：$port)${NC}"
        fi
    done
    
    echo ""
    echo "============================================"
    echo "  快速访问链接"
    echo "============================================"
    echo ""
    echo -e "Nacos 控制台：     ${GREEN}http://localhost:8848/nacos${NC} (需独立部署)"
    echo -e "Sentinel 控制台：  ${GREEN}http://localhost:8080${NC}"
    echo -e "API 网关入口：     ${GREEN}http://localhost:9000${NC}"
    echo ""
    echo -e "用户服务 API:      ${GREEN}http://localhost:9000/api/user${NC}"
    echo -e "订单服务 API:      ${GREEN}http://localhost:9000/api/order${NC}"
    echo ""
    echo "查看日志命令:"
    echo "  tail -f ${LOG_DIR}/nacos.log"
    echo "  tail -f ${LOG_DIR}/user-service.log"
    echo "  tail -f ${LOG_DIR}/order-service.log"
    echo "  tail -f ${LOG_DIR}/gateway.log"
    echo ""
}

# 主函数
main() {
    case "${1:-start}" in
        start)
            check_java
            check_nacos
            stop_all
            build_project
            start_user_service
            start_order_service
            start_gateway
            show_status
            ;;
        stop)
            stop_all
            ;;
        restart)
            stop_all
            sleep 2
            main start
            ;;
        status)
            show_status
            ;;
        *)
            echo "用法：$0 {start|stop|restart|status}"
            exit 1
            ;;
    esac
}

# 执行主函数
main "$@"
