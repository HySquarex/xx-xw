#!/bin/bash

# 模拟频繁请求导致线程池泄漏的测试脚本
# 每个请求都会创建多个线程池但不关闭

BASE_URL="http://localhost:8080"
ENDPOINT="/test/leak"

echo "=========================================="
echo "线程池内存泄漏 - 频繁请求压力测试"
echo "=========================================="
echo ""

# 参数配置
REQUEST_COUNT=${1:-50}           # 默认发送 50 个请求
TASKS_PER_REQUEST=${2:-5}        # 每个请求创建 5 个线程池
DATA_SIZE=${3:-1024}             # 每个任务 1024KB 数据
DELAY=${4:-0.1}                  # 请求间隔 0.1 秒

echo "配置参数:"
echo "  - 总请求数：$REQUEST_COUNT"
echo "  - 每请求线程池数：$TASKS_PER_REQUEST"
echo "  - 数据大小：${DATA_SIZE}KB"
echo "  - 请求间隔：${DELAY}秒"
echo ""

# 统计信息
SUCCESS=0
FAIL=0

echo "开始发送请求..."
echo "----------------------------------------"

for i in $(seq 1 $REQUEST_COUNT); do
    TIMESTAMP=$(date +%H:%M:%S)
    
    RESPONSE=$(curl -s -w "\n%{http_code}" "${BASE_URL}${ENDPOINT}?count=${TASKS_PER_REQUEST}&dataSize=${DATA_SIZE}")
    HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
    BODY=$(echo "$RESPONSE" | head -n-1)
    
    if [ "$HTTP_CODE" = "200" ]; then
        SUCCESS=$((SUCCESS + 1))
        echo "[$TIMESTAMP] ✓ 请求 $i/$REQUEST_COUNT - $BODY"
    else
        FAIL=$((FAIL + 1))
        echo "[$TIMESTAMP] ✗ 请求 $i/$REQUEST_COUNT - HTTP $HTTP_CODE"
    fi
    
    # 每 10 个请求显示一次统计
    if [ $((i % 10)) -eq 0 ]; then
        echo "----------------------------------------"
        echo ">>> 进度：$i/$REQUEST_COUNT (成功:$SUCCESS, 失败:$FAIL)"
        echo ">>> 已创建线程池总数：$((i * TASKS_PER_REQUEST))"
        echo "----------------------------------------"
    fi
    
    sleep $DELAY
done

echo ""
echo "=========================================="
echo "测试完成！"
echo "=========================================="
echo "总请求数：$REQUEST_COUNT"
echo "成功：$SUCCESS"
echo "失败：$FAIL"
echo "创建线程池总数：$((REQUEST_COUNT * TASKS_PER_REQUEST))"
echo ""
echo "提示："
echo "1. 使用 jvisualvm 观察堆内存和线程数变化"
echo "2. 访问清理接口：curl ${BASE_URL}/test/cleanup"
echo "=========================================="
