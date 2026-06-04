package com.base.jdk8_21;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VThread {
    public static void main(String[] args) throws InterruptedException {
        Thread vThread = Thread.ofVirtual().start(() -> {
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
        vThread.join();

    }
}
