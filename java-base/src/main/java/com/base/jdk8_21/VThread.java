package com.base.jdk8_21;


import java.util.concurrent.*;

/**
 * 虚拟线程的使用
 * 虚拟线程的底层依赖的是底层的线程池,底层线程池是ForkJoinPool
 *
 * 因为虚拟线程可以轻易的创建数十万个，所以在使用ThreadLocal的时候若使用不当会导致内存方面的问题
 * jdk21 提供了ScopedValue来代替ThreadLocal，但是这个特性在jdk21中仍然是预览版，可能会在下个版本发布
 * 所以在使用虚拟线程和ThreadLocal的时候要注意一下，另外期待ScopedValue吧
 */
public class VThread {
    public static void main(String[] args) throws InterruptedException {
        /*Thread vThread = Thread.ofVirtual().start(() -> {
            System.out.println("hello world");
        });

        try (ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()){
            for (int i = 0; i < 100; i++) {
                int finalI = i;
                executorService.submit(() -> {
                    System.out.println(Math.pow(2, finalI));
                });
            }
        }
        vThread.join();*/

        testVThread();

    }

    public static void testVThread() throws InterruptedException {
        // 创建方式1,直接启动虚拟线程
        Thread thread1 = Thread.ofVirtual().name("v-thread1").start(new Runnable() {
            @Override
            public void run() {
                System.out.println("virtual thread 1");
            }
        });
        // 创建方式2，直接启动虚拟线程
        Thread thread = Thread.startVirtualThread(new Runnable() {
            @Override
            public void run() {
                System.out.println("virtual thread 2");
            }
        });

        // i创建方式3，通过线程池的方式创建
        // 通过线程池方式创建虚拟线程，虽然是使用线程池的方法，但是实际上没有池的概念了，每个任务一个虚拟线程
        // 虚拟线程的依赖于底层的载体线程，通过M：N的方式让底层先吃进行调度，底层线程池由ForkJoinPool实现
        try (ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()){
            for (int i = 0; i < 100; i++) {
                int finalI = i;
                executorService.submit(() -> {
                    System.out.println(Math.pow(2, finalI));
                });
            }
        }

        // 创建方式4 通过虚拟线程工厂来创建，创建之后需要手动start()
        ThreadFactory factory = Thread.ofVirtual().factory();
        Thread thread2 = factory.newThread(new Runnable() {
            @Override
            public void run() {
                System.out.println("virtual thread 4");
            }
        });
        thread2.start();


        // 创建方式4,通过工厂方式定义，并设置名称
        ExecutorService executorService = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("v-thread-", 1).factory()
        );
        executorService.submit(() -> {
            System.out.println(Thread.currentThread().getName()+"virtual thread 5");
        });


        Thread.sleep(1000);
    }

    public static void completableFutureVThread(){
        // 1. 创建虚拟线程执行器
        try (ExecutorService virtualExecutor = Executors.newVirtualThreadPerTaskExecutor()) {

            // 2. 提交异步任务，指定虚拟线程执行器
            CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
                        try {
                            Thread.sleep(1000); // 模拟 I/O 阻塞
                            return "API 请求结果";
                        } catch (InterruptedException e) {
                            throw new RuntimeException("I/O 中断", e);
                        }
                    }, virtualExecutor)
                    .orTimeout(2, TimeUnit.SECONDS)      // 设置超时时间
                    .exceptionally(ex -> "错误: " + ex.getMessage()) // 异常处理
                    .thenApply(String::toUpperCase);     // 结果转换

            // 3. 阻塞等待结果
            String result = future.join();
            System.out.println("最终结果: " + result);
        }
    }


}
