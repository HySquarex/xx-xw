package com.base.limitflow;

/**
 * 滚动窗口限流
 */
public class SlidingWindowLimiter {
    private final long limit;
    private final int bucketSize;
    private final long[] bucketArray;  // 改成 long[]，避免空指针
    private final long bucketMillis;
    private long lastBucketNum;        // 上一次的桶号（必须更新）

    public SlidingWindowLimiter(long limit, long windowTime, int bucketSize) {
        this.limit = limit;
        this.bucketSize = bucketSize;
        this.bucketMillis = windowTime / bucketSize;
        this.bucketArray = new long[bucketSize]; // 自动全部 0
    }

    public synchronized boolean tryAcquire() {
        long now = System.currentTimeMillis();
        long currentBucketNum = now / bucketMillis;   // 当前桶号
        int idx = (int) (currentBucketNum % bucketSize); // 当前数组下标

        // ==========================================
        // 核心修复：超过整个窗口 → 全清
        // ==========================================
        if (currentBucketNum - lastBucketNum >= bucketSize) {
            for (int i = 0; i < bucketSize; i++) {
                bucketArray[i] = 0;
            }
        } else {
            // ==========================================
            // 关键：清理 从 idx 开始往后的 N 个旧桶（你方向对，但要清“过期桶”）
            // ==========================================
            long needClean = currentBucketNum - lastBucketNum;
            int cleanIdx = idx;

            for (int i = 0; i < needClean; i++) {
                bucketArray[cleanIdx] = 0;  // 覆盖最旧的桶
                cleanIdx = (cleanIdx + 1) % bucketSize;
            }
        }

        // 统计总数
        long total = 0;
        for (long count : bucketArray) {
            total += count;
        }

        if (total < limit) {
            bucketArray[idx]++;
            lastBucketNum = currentBucketNum; // ✅ 必须更新
            return true;
        }
        return false;
    }
}