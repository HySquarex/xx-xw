package com.xx.util;

import java.util.concurrent.*;

/**
 * 演示工具类创建线程池导致的内存泄漏
 */
public class ThreadPoolExecutorUtil {
    
    /**
     * 场景 1：每次调用都创建新线程池执行任务
     * 这是最常见的内存泄漏场景！
     */
    public static ExecutorService executeAndReturn() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(5);
       return executor;
    }

}
