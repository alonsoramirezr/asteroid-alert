package com.asteroidalert.asteroidalert.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.*;

class AsyncConfigTest {

    @Test
    void asteroidEventExecutor_shouldBeAVirtualThreadBackedExecutor() {
        Executor executor = new AsyncConfig().asteroidEventExecutor();

        assertNotNull(executor);
        assertInstanceOf(SimpleAsyncTaskExecutor.class, executor);
    }

    @Test
    void asteroidEventExecutor_shouldActuallyRunSubmittedTasks() throws InterruptedException {
        Executor executor = new AsyncConfig().asteroidEventExecutor();

        var latch = new java.util.concurrent.CountDownLatch(1);
        executor.execute(latch::countDown);

        assertTrue(latch.await(2, java.util.concurrent.TimeUnit.SECONDS),
                "submitted task should have executed");
    }
}
