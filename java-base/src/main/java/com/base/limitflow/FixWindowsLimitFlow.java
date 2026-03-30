package com.base.limitflow;

/**
 * 固定窗口限流
 * 如何使用：
 * 通过currenthashmap为每一个接口持有一个单例的限流器
 */
public class FixWindowsLimitFlow {
    private Long limit;
    private Long window;
    private Long lastTime;
    private long count;

    public FixWindowsLimitFlow(Long limit, Long window) {
        this.limit = limit;
        this.window = window;
        this.lastTime = System.currentTimeMillis();
    }

    public synchronized boolean tryAcquire() {
        long now = System.currentTimeMillis();
        //超过窗口时间，重置窗口
        if (now - lastTime > window){
            count=0;
            lastTime=now;
        }
            // 判断是否超过限流
            if (count < limit) {
                count++;
                return true;
            } else {
                return false;
            }

    }
}
