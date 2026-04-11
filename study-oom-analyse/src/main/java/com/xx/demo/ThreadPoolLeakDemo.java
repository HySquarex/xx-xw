package com.xx.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 独立的线程池泄漏演示程序
 * 可以在 main 方法中直接运行观察效果
 */
public class ThreadPoolLeakDemo {
    
    // 模拟缓存的线程池集合
    private static final List<ExecutorService> executorCache = new ArrayList<>();
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 线程池内存泄漏演示 ===");
        System.out.println("初始活跃线程数：" + Thread.activeCount());
        
        // 模拟多次请求，每次都创建线程池但不关闭
        for (int i = 0; i < 20; i++) {
            createAndLeakThreadPool("Request-" + i);
            
            if ((i + 1) % 5 == 0) {
                System.out.println("已执行 " + (i + 1) + " 次请求");
                System.out.println("当前活跃线程数：" + Thread.activeCount());
                System.out.println("缓存的线程池数量：" + executorCache.size());
                
                // 短暂暂停，观察效果
                Thread.sleep(1000);
            }
        }
        
        System.out.println("\n=== 最终状态 ===");
        System.out.println("缓存的线程池数量：" + executorCache.size());
        System.out.println("当前活跃线程数：" + Thread.activeCount());
        System.out.println("\n提示：");
        System.out.println("1. 使用 jvisualvm 连接此进程观察堆内存");
        System.out.println("2. 可以看到大量线程未被释放");
        System.out.println("3. 每个线程持有的大对象也无法被 GC 回收");
        
        // 保持程序运行，方便观察
        Thread.sleep(Long.MAX_VALUE);
    }
    
    /**
     * 模拟业务方法：创建线程池处理任务，但不关闭
     */
    private static void createAndLeakThreadPool(String requestId) {
        // 创建固定大小的线程池
        ExecutorService executor = Executors.newFixedThreadPool(5);
        
        // 模拟大对象（实际场景可能是查询的数据库结果、文件内容等）
        byte[] largeData = new byte[1024 * 1024]; // 1MB
        
        // 提交任务
        executor.submit(() -> {
            try {
                // 模拟业务处理
                Thread.sleep(3000);
                System.out.println(requestId + " 处理完成，数据大小：" + largeData.length + " bytes");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        
        // 问题关键：忘记关闭线程池！
        // executor.shutdown(); // 缺少这行
        
        // 更糟糕的是，把线程池添加到缓存集合中
        // 这导致线程池永远无法被垃圾回收
        executorCache.add(executor);
    }
}
