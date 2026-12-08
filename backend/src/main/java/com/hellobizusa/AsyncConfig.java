package com.hellobizusa;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

// Background jobs (AI indexing after a listing import, emails, alerts) run on a small fixed pool
// with a waiting line. Each job holds a database connection while it waits for OpenAI, so only a
// few may run at once. Extra jobs wait in the line instead of blocking the visitor request that
// created them: a request that had to wait kept its own database connection busy, and after a
// large import every connection ended up waiting, so the site answered 500 after 30 seconds.
@Configuration
class AsyncConfig {

    @Bean(name = {"applicationTaskExecutor", "taskExecutor"})
    ThreadPoolTaskExecutor applicationTaskExecutor(@Value("${ASYNC_CONCURRENCY:2}") int threads) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(threads);
        ex.setMaxPoolSize(threads);
        ex.setQueueCapacity(Integer.MAX_VALUE);
        ex.setThreadNamePrefix("background-");
        ex.setWaitForTasksToCompleteOnShutdown(false);
        ex.initialize();
        return ex;
    }
}
