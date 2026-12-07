package org.neidas.triage.triage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Separate thread pool for triage (design document, section 4). Slow or hanging AI calls only occupy these threads,
 * so the web threads that accept comments stay free and answer immediately.
 */
@Configuration
public class TriageExecutorConfig {

    public static final String TRIAGE_EXECUTOR = "triageExecutor";

    @Bean(name = TRIAGE_EXECUTOR)
    ThreadPoolTaskExecutor triageExecutor(@Value("${triage.executor.threads}") int threads,
                                          @Value("${triage.executor.queue-capacity}") int queueCapacity) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("triage-");
        executor.initialize();
        return executor;
    }
}
