package com.base.limitflow;

import java.util.concurrent.Semaphore;

public class SemaphoreLimiter {
    private Semaphore semaphore;

    public SemaphoreLimiter(int permits) {
        this.semaphore = new Semaphore(permits);
    }

    public boolean tryAcquire() {
        return semaphore.tryAcquire();
    }

    public void release() {
        semaphore.release();
    }

}
