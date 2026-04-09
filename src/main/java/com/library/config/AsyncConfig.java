package com.library.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Async executor configuration for the application.
 * Defines two beans:
 * <ul>
 *   <li>{@code notificationExecutor} – bounded thread pool for wishlist notification fan-out.</li>
 *   <li>{@code virtualThreadExecutor} – unbounded virtual-thread executor for lightweight tasks.</li>
 * </ul>
 */
@Slf4j
@Configuration
public class AsyncConfig {

    @Value("${notification.worker.core-pool-size:4}")
    private int corePoolSize;

    @Value("${notification.worker.max-pool-size:20}")
    private int maxPoolSize;

    @Value("${notification.worker.queue-capacity:10000}")
    private int queueCapacity;

    @Value("${notification.worker.thread-name-prefix:notification-}")
    private String threadNamePrefix;

    /**
     * Dedicated executor for wishlist notification tasks.
     * Named bean injected via @Async("notificationExecutor").
     */
    @Bean(name = "notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(threadNamePrefix);
        executor.setRejectedExecutionHandler((r, pool) ->
                log.error("Notification task rejected — queue full. Consider scaling pool or adding a queue broker."));
        executor.initialize();
        return executor;
    }

    /**
     * Virtual-thread executor exposed as a bean for any component that
     * wants explicit VT execution (beyond the Spring boot auto-config).
     */
    @Bean(name = "virtualThreadExecutor")
    public Executor virtualThreadExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
