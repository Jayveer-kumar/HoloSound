package com.spatialaudio.converter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {

    /**
     * Conversions are CPU + RAM heavy (a 4 minute song in 16D needs a few GB of heap), so by default only
     * ONE runs at a time and the rest wait in the queue. Raise "holosound.workers" only if you have the RAM.
     */
    @Bean(name = "conversionExecutor")
    public Executor conversionExecutor(@Value("${holosound.workers:1}") int workers,
                                       @Value("${holosound.max-queue:10}") int queue) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(workers);
        ex.setMaxPoolSize(workers);
        ex.setQueueCapacity(Math.max(queue, 1) + 5);
        ex.setThreadNamePrefix("holosound-");
        ex.setWaitForTasksToCompleteOnShutdown(false);
        ex.initialize();
        return ex;
    }
}
