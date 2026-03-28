#!/bin/bash

# ============================================
# 快速启动 Nacos (Docker 方式)
# ============================================

echo "============================================"
echo "  启动 Nacos Server"
echo "============================================"
echo ""

# 检查 Docker 是否安装
if ! command -v docker &> /dev/null; then
    echo "错误：未检测到 Docker，请先安装 Docker"
    exit 1
fi

# 检查 Nacos 是否已在运行
if curl -s http://localhost:8848/nacos > /dev/null 2>&1; then
    echo "✓ Nacos Server 已经在运行"
    echo "  访问地址：http://localhost:8848/nacos"
    echo "  账号密码：nacos/nacos"
    exit 0
fi

# 停止并删除旧的 Nacos 容器
echo "正在清理旧的 Nacos 容器..."
docker rm -f nacos 2>/dev/null

# 启动 Nacos
echo "正在启动 Nacos Server..."
docker run -d \
  --name nacos \
  -e MODE=standalone \
  -e SPRING_DATASOURCE_PLATFORM=mysql \
  -e MYSQL_SERVICE_HOST=localhost \
  -e MYSQL_SERVICE_PORT=3306 \
  -e MYSQL_SERVICE_DB_NAME=nacos_config \
  -e MYSQL_SERVICE_USER=root \
  -e MYSQL_SERVICE_PASSWORD=root \
  -p 8848:8848 \
  -p 9848:9848 \
  nacos/nacos-server:2.3.0

# 等待 Nacos 启动
echo "等待 Nacos 启动..."
for i in {1..30}; do
    if curl -s http://localhost:8848/nacos > /dev/null 2>&1; then
        echo ""
        echo "============================================"
        echo "  ✓ Nacos Server 启动成功!"
        echo "============================================"
        echo ""
        echo "  访问地址：http://localhost:8848/nacos"
        echo "  账号密码：nacos/nacos"
        echo ""
        echo "  查看日志：docker logs -f nacos"
        echo "  停止服务：docker stop nacos"
        echo ""
        exit 0
    fi
    echo -n "."
    sleep 1
done

echo ""
echo "错误：Nacos 启动超时，请查看日志"
echo "查看日志命令：docker logs -f nacos"
exit 1
