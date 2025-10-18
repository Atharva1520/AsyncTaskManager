package com.ctpb.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class AsyncConfig {

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);        // min threads
        executor.setMaxPoolSize(10);        // max threads
        executor.setQueueCapacity(50);      // tasks waiting in queue
        executor.setThreadNamePrefix("Worker-");
        executor.initialize();
        return executor;
    }
}
