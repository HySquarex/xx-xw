package com.xx.rpc.util;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class ThreadPoolUtils {
    private static final Map<String, ExecutorService> THREAD_POOL_MAP = new ConcurrentHashMap<>();
    private static final int CPU_COUNT = Runtime.getRuntime().availableProcessors();
    private static final int CPU_INTENSIVE_POOL_SIZE = CPU_COUNT +1;
    private static final int IO_INTENSIVE_POOL_SIZE = CPU_COUNT * 2;

    private static final Long DEFAULT_KEEP_ALIVE_TIME = 60L;
    private static final int DEFAULT_QUEUE_CAPACITY = 128;

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("JVM关闭钩子触发，开始优雅关闭所有线程池");
            shutdownAll();
            log.info("所有线程池已关闭");
        }, "thread-pool-shutdown-hook"));
    }


    public static ExecutorService createCpuIntensiveThreadPool(String poolNamePrefix){
        return createThreadPool(CPU_INTENSIVE_POOL_SIZE,CPU_INTENSIVE_POOL_SIZE,DEFAULT_KEEP_ALIVE_TIME,DEFAULT_QUEUE_CAPACITY,poolNamePrefix,false);
    }

    public static ExecutorService createIoIntensiveThreadPool(String poolNamePrefix){
        return createThreadPool(IO_INTENSIVE_POOL_SIZE,IO_INTENSIVE_POOL_SIZE,DEFAULT_KEEP_ALIVE_TIME,DEFAULT_QUEUE_CAPACITY,poolNamePrefix,false);
    }



    public static ExecutorService createThreadPool(int corePoolSize, int maximumPoolSize, String poolNamePrefix){
        return createThreadPool(corePoolSize, maximumPoolSize, DEFAULT_KEEP_ALIVE_TIME, DEFAULT_QUEUE_CAPACITY, poolNamePrefix, false);
    }

    public static ExecutorService createThreadPool(int corePoolSize, int maximumPoolSize, long keepAliveTime,String poolNamePrefix){
        return createThreadPool(corePoolSize, maximumPoolSize, keepAliveTime, DEFAULT_QUEUE_CAPACITY, poolNamePrefix, false);
    }

    public static ExecutorService createThreadPool(int corePoolSize, int maximumPoolSize, long keepAliveTime,int queueCapacity,String poolNamePrefix){
        return createThreadPool(corePoolSize, maximumPoolSize, keepAliveTime, queueCapacity, poolNamePrefix, false);
    }

    public static ExecutorService createThreadPool(int corePoolSize, int maximumPoolSize, long keepAliveTime,int queueCapacity,String poolNamePrefix,boolean isDaemon){
        if (THREAD_POOL_MAP.containsKey(poolNamePrefix)){
            return THREAD_POOL_MAP.get(poolNamePrefix);
        }
        ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(corePoolSize, maximumPoolSize, keepAliveTime, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>(queueCapacity), new ThreadFactory() {
            private final AtomicLong threadNumber = new AtomicLong(1);

            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r);
                thread.setName(poolNamePrefix + "-" + threadNumber.getAndIncrement());
                thread.setDaemon(isDaemon);
                return thread;
            }
        });
        THREAD_POOL_MAP.put(poolNamePrefix, threadPoolExecutor);
        return threadPoolExecutor;
    }

    public static void shutdownAll(){
        THREAD_POOL_MAP.entrySet().parallelStream().forEach(
                entry -> {
                    ExecutorService executorService = entry.getValue();
                    executorService.shutdown();
                    log.info("线程池：{}开始关闭", entry.getKey());
                    try {
                        if (executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                            log.info("线程池：{}已成功关闭", entry.getKey());
                        } else {
                            log.warn("线程池：{}未能在规定时间内关闭，正在强制关闭", entry.getKey());
                            executorService.shutdownNow();
                        }
                    } catch (InterruptedException e) {
                        log.error("线程池：{}关闭异常", entry.getKey(), e);
                        executorService.shutdownNow();
                    }
                }
        );
    }

}
