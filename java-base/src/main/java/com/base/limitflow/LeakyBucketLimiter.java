package com.base.limitflow;

public class LeakyBucketLimiter {
    private final long rate;         // 每秒处理多少个
    private final long capacity;     // 桶容量
    private long water;              // 当前水量（请求数）
    private long lastLeakTime;

    public LeakyBucketLimiter(long capacity, long rate) {
        this.capacity = capacity;
        this.rate = rate;
        this.lastLeakTime = System.currentTimeMillis();
    }

    // 真正匀速：会阻塞/等待到能漏水为止
    public synchronized boolean acquire() throws InterruptedException {
        long now = System.currentTimeMillis();

        // 1. 先漏水
        long millisPass = now - lastLeakTime;
        long leaked = millisPass * rate / 1000;
        water = Math.max(0, water - leaked);
        lastLeakTime = now;

        // 2. 桶满直接拒绝
        if (water >= capacity) {
            return false;
        }

        // 3. 加水（入队）
        water++;

        // ==============================================
        // 关键：匀速在这里！
        // 计算当前这滴水“需要等多久才能漏出去”
        // ==============================================
        long waitMillis = (long) ((water * 1000.0) / rate);
        if (waitMillis > 0) {
            Thread.sleep(waitMillis);
        }

        return true;
    }
}
