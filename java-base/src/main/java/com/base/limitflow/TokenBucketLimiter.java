package com.base.limitflow;

public class TokenBucketLimiter {
    private final int maxTokens;    // 桶最大容量
    private final int rate;         // 每秒生成令牌数
    private long lastTime;          // 上次刷新时间（long 基本类型）
    private int currentTokens;      // 当前令牌数

    public TokenBucketLimiter(int maxTokens, int rate) {
        this.maxTokens = maxTokens;
        this.rate = rate;
        this.lastTime = System.currentTimeMillis();
        this.currentTokens = maxTokens; // 初始满令牌
    }

    public synchronized boolean tryAcquire() {
        long now = System.currentTimeMillis();

        // ====================== 核心修复 ======================
        // 计算毫秒间隔，精确生成令牌（关键！不要除以 1000）
        // ======================================================
        long millisPass = now - lastTime;
        if (millisPass > 0) {
            // 精确计算：毫秒 → 令牌
            long newTokens = millisPass * rate / 1000;
            currentTokens = (int) Math.min(maxTokens, currentTokens + newTokens);
            lastTime = now;
        }

        // 尝试获取令牌
        if (currentTokens > 0) {
            currentTokens--;
            return true;
        }
        return false;
    }
}
