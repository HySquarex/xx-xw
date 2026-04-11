package com.xx.service;

import com.xx.pojo.BigObject;
import com.xx.util.ThreadPoolExecutorUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * 演示线程池不关闭导致的内存泄漏问题
 * 
 * 问题分析：
 * 1. 每次调用 createUnboundedThreadPool 都会创建新的线程池
 * 2. 线程池不关闭，导致线程资源无法释放
 * 3. 线程持有对大对象的引用，阻止 GC 回收
 * 4. 最终导致 OOM
 */
public class ThreadPoolLeakService {
    
    // 模拟内存泄漏的线程池集合（实际场景中可能是静态集合或缓存）
    private static final List<ExecutorService> leakedExecutors = new ArrayList<>();
    
    /**
     * 模拟业务方法：每次调用都创建新的线程池但不关闭
     * 这是典型的内存泄漏场景
     * 
     * @param taskId 任务 ID
     * @param dataSizeKB 数据大小（KB）
     */
    public void executeTaskWithData(String taskId, int dataSizeKB) throws Exception {
        ExecutorService executorService = ThreadPoolExecutorUtil.executeAndReturn();

        // 提交任务，任务持有大对象的引用
        executorService.submit(() -> {
            try {
                // 模拟长时间运行的任务
                Thread.sleep(100);
                BigObject bigObject = BigObject.getInstance();
                System.out.println(bigObject.toString());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        
        // 关键问题：没有关闭线程池！
        // executor.shutdown(); // 缺少这行代码
        
        // 更糟糕的是，还把线程池添加到集合中，导致永久无法回收
        //leakedExecutors.add(executor);
    }
    
    /**
     * 使用有界队列但同样不关闭线程池
     */
    public void executeWithBoundedQueue(String taskId) {
        // 虽然有界队列，但线程池本身仍然泄漏
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
            5,  // corePoolSize
            20, // maximumPoolSize
            60L, TimeUnit.SECONDS, // keepAliveTime
            new ArrayBlockingQueue<>(100), // 有界队列
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
        
        byte[] data = new byte[512 * 1024]; // 512KB
        
        executor.submit(() -> {
            System.out.println("Task: " + taskId + " executing with data");
            // 使用 data
            return data.length;
        });
        
        // 忘记关闭
        leakedExecutors.add(executor);
    }
    
    /**
     * 正确的做法：使用 try-finally 确保关闭
     */
    public void correctExecuteTask(String taskId) {
        ExecutorService executor = Executors.newFixedThreadPool(5);
        try {
            byte[] data = new byte[1024 * 1024];
            
            Future<?> future = executor.submit(() -> {
                System.out.println("Correctly processing: " + taskId);
            });
            
            future.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            // 确保关闭线程池
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
    
    /**
     * 获取当前泄漏的线程池数量
     */
    public int getLeakedExecutorCount() {
        return leakedExecutors.size();
    }
    
    /**
     * 清理所有泄漏的线程池（用于修复）
     */
    public void cleanupAllExecutors() {
        for (ExecutorService executor : leakedExecutors) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        leakedExecutors.clear();
        System.gc(); // 建议 GC
    }
}
