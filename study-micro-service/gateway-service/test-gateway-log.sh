#!/bin/bash

# 网关日志功能测试脚本
# 用于演示和验证网关日志记录功能

GATEWAY_URL="http://localhost:9000"
USER_SERVICE_URL="$GATEWAY_URL/api/user"
ORDER_SERVICE_URL="$GATEWAY_URL/api/order"

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 打印标题
print_title() {
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}========================================${NC}"
}

# 打印测试项
print_test() {
    echo -e "${YELLOW}[测试] $1${NC}"
}

# 打印成功
print_success() {
    echo -e "${GREEN}[✓] $1${NC}"
}

# 打印信息
print_info() {
    echo -e "${BLUE}[i] $1${NC}"
}

# 检查网关是否运行
check_gateway() {
    print_info "检查网关服务是否运行..."

    if ! nc -z localhost 9000 2>/dev/null; then
        echo -e "${RED}[✗] 网关服务未运行 (端口 9000)${NC}"
        echo -e "${RED}请先启动网关: cd gateway-service && mvn spring-boot:run${NC}"
        exit 1
    fi

    print_success "网关服务正在运行"
}

# 测试 1: GET 请求
test_get_request() {
    print_title "测试 1: GET 请求"
    print_test "获取用户信息"

    echo -e "${BLUE}请求命令:${NC}"
    echo "curl -v $USER_SERVICE_URL/1"
    echo ""

    echo -e "${BLUE}响应结果:${NC}"
    curl -v "$USER_SERVICE_URL/1" 2>&1 | head -20

    echo ""
    print_info "网关输出的日志应该包含:"
    echo "  - 原始请求地址: GET http://localhost:9000/api/user/1"
    echo "  - 路由之后的地址: http://localhost:8081/api/user/1"
    echo "  - 响应状态码: 200"
    echo "  - 处理耗时: X ms"
    echo ""
}

# 测试 2: POST 请求
test_post_request() {
    print_title "测试 2: POST 请求"
    print_test "创建订单"

    echo -e "${BLUE}请求命令:${NC}"
    echo "curl -X POST $ORDER_SERVICE_URL \\"
    echo "  -H 'Content-Type: application/json' \\"
    echo "  -d '{\"userId\": 1, \"productName\": \"iPhone\", \"amount\": 5999}'"
    echo ""

    echo -e "${BLUE}响应结果:${NC}"
    curl -X POST "$ORDER_SERVICE_URL" \
      -H "Content-Type: application/json" \
      -d '{"userId": 1, "productName": "iPhone", "amount": 5999}' \
      -v 2>&1 | head -30

    echo ""
    print_info "网关输出的日志应该包含:"
    echo "  - 原始请求地址: POST http://localhost:9000/api/order"
    echo "  - 请求头: Content-Type=application/json"
    echo "  - 路由之后的地址: http://localhost:8082/api/order"
    echo "  - 响应状态码: 200 或 201"
    echo ""

    # 如果启用了详细日志，还会显示:
    echo -e "${YELLOW}如果启用了详细日志 (detail-enabled: true)，还会显示:${NC}"
    echo "  - 请求体: {\"userId\": 1, ...}"
    echo "  - 响应体大小: X bytes"
    echo "  - 请求 ID: XXXXX"
    echo ""
}

# 测试 3: 查询参数
test_query_params() {
    print_title "测试 3: 带查询参数的请求"
    print_test "获取用户信息（带查询参数）"

    echo -e "${BLUE}请求命令:${NC}"
    echo "curl '$USER_SERVICE_URL/1?expand=true&fields=id,name'"
    echo ""

    echo -e "${BLUE}响应结果:${NC}"
    curl "$USER_SERVICE_URL/1?expand=true&fields=id,name" -v 2>&1 | head -20

    echo ""
    print_info "网关输出的日志应该包含:"
    echo "  - 原始请求地址: GET http://localhost:9000/api/user/1?expand=true&fields=id,name"
    echo "  - 请求查询参数: expand=true, fields=id,name"
    echo ""
}

# 测试 4: 自定义请求头
test_custom_headers() {
    print_title "测试 4: 自定义请求头"
    print_test "带自定义请求头的请求"

    echo -e "${BLUE}请求命令:${NC}"
    echo "curl -H 'Authorization: Bearer token123' \\"
    echo "     -H 'X-Custom-Header: test' \\"
    echo "     '$USER_SERVICE_URL/1'"
    echo ""

    echo -e "${BLUE}响应结果:${NC}"
    curl -H "Authorization: Bearer token123" \
         -H "X-Custom-Header: test" \
         "$USER_SERVICE_URL/1" -v 2>&1 | head -25

    echo ""
    print_info "网关输出的日志应该包含:"
    echo "  - 请求头中的 Authorization 和其他自定义头"
    echo ""
}

# 测试 5: 错误请求（404）
test_error_request() {
    print_title "测试 5: 错误请求"
    print_test "请求不存在的资源"

    echo -e "${BLUE}请求命令:${NC}"
    echo "curl '$USER_SERVICE_URL/99999'"
    echo ""

    echo -e "${BLUE}响应结果:${NC}"
    curl "$USER_SERVICE_URL/99999" -v 2>&1 | head -20

    echo ""
    print_info "网关输出的日志应该包含:"
    echo "  - 响应状态码: 404"
    echo "  - 显示请求到达了后端服务但返回 404"
    echo ""
}

# 性能测试
test_performance() {
    print_title "测试 6: 性能测试"
    print_test "发送 100 个并发请求"

    echo -e "${BLUE}使用 ApacheBench (ab) 进行性能测试:${NC}"
    echo "ab -n 100 -c 10 http://localhost:9000/api/user/1"
    echo ""

    if command -v ab &> /dev/null; then
        ab -n 100 -c 10 http://localhost:9000/api/user/1
        print_success "性能测试完成"
    else
        print_info "ApacheBench 未安装，跳过性能测试"
        echo "  安装方法:"
        echo "  - macOS: brew install httpd"
        echo "  - Ubuntu: sudo apt-get install apache2-utils"
        echo "  - CentOS: sudo yum install httpd-tools"
    fi
    echo ""
}

# 日志配置说明
show_config_tips() {
    print_title "日志配置说明"

    echo -e "${YELLOW}基础日志（默认启用）:${NC}"
    echo "  记录原始请求、路由地址、响应状态码等基础信息"
    echo "  配置: gateway.log.enabled: true"
    echo ""

    echo -e "${YELLOW}详细日志（默认禁用）:${NC}"
    echo "  额外记录请求体、响应体大小等详细信息"
    echo "  配置: gateway.log.detail-enabled: true"
    echo "  注意: 启用会有性能影响，仅在开发/测试时使用"
    echo ""

    echo -e "${YELLOW}环境配置:${NC}"
    echo "  开发环境 (dev)    : application-dev.yml    - 启用详细日志"
    echo "  测试环境 (test)   : application-test.yml   - 启用详细日志"
    echo "  生产环境 (prod)   : application-prod.yml   - 仅基础日志"
    echo ""

    echo -e "${YELLOW}启动命令:${NC}"
    echo "  开发: mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=dev'"
    echo "  测试: mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=test'"
    echo "  生产: mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=prod'"
    echo ""
}

# 主函数
main() {
    print_title "网关日志功能测试脚本"

    check_gateway

    echo ""
    read -p "按 Enter 开始测试..." -t 5 || true
    echo ""

    # 运行所有测试
    test_get_request
    read -p "按 Enter 继续下一个测试..." -t 3 || true
    echo ""

    test_post_request
    read -p "按 Enter 继续下一个测试..." -t 3 || true
    echo ""

    test_query_params
    read -p "按 Enter 继续下一个测试..." -t 3 || true
    echo ""

    test_custom_headers
    read -p "按 Enter 继续下一个测试..." -t 3 || true
    echo ""

    test_error_request
    read -p "按 Enter 继续下一个测试..." -t 3 || true
    echo ""

    read -p "是否运行性能测试? (y/n, 默认n) " -t 3 || true
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        test_performance
    fi
    echo ""

    show_config_tips

    print_title "测试完成"
    print_success "所有测试已执行完毕"
    print_info "请查看网关的日志输出，验证记录的信息是否正确"
}

# 运行主函数
main

