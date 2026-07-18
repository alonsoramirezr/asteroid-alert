package com.asteroidalert.asteroidalert.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "asteroidEventExecutor")
    public Executor asteroidEventExecutor() {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("asteroid-event-");
        executor.setVirtualThreads(true);
        return executor;
    }
}
