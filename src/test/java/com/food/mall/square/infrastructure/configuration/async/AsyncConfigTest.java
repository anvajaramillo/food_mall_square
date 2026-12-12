package com.food.mall.square.infrastructure.configuration.async;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsyncConfigTest {

    private static final String THREAD_NAME_PREFIX = "trace-";
    private static final long WAIT_SECONDS = 5;

    private final AsyncTaskExecutor traceExecutor = new AsyncConfig().traceExecutor();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void traceExecutorShouldPropagateTheSecurityContext() {
        assertInstanceOf(DelegatingSecurityContextAsyncTaskExecutor.class, traceExecutor);
    }

    // the bearer filter reads the token from the SecurityContext of the thread that sends the request
    @Test
    void traceExecutorShouldRunTasksInATraceThreadWithTheCallerAuthentication() throws Exception {
        Authentication caller = new TestingAuthenticationToken("4", "token");
        SecurityContextHolder.getContext().setAuthentication(caller);
        String callerThread = Thread.currentThread().getName();

        Future<Authentication> seenAuthentication = traceExecutor.submit(
                () -> SecurityContextHolder.getContext().getAuthentication());
        Future<String> threadName = traceExecutor.submit(() -> Thread.currentThread().getName());

        assertSame(caller, seenAuthentication.get(WAIT_SECONDS, TimeUnit.SECONDS));
        assertTrue(threadName.get(WAIT_SECONDS, TimeUnit.SECONDS).startsWith(THREAD_NAME_PREFIX));
        assertNotEquals(callerThread, threadName.get(WAIT_SECONDS, TimeUnit.SECONDS));
    }

    @Test
    void traceExecutorShouldRunTasksWithoutAuthenticationWhenTheCallerHasNone() throws Exception {
        Future<Authentication> seenAuthentication = traceExecutor.submit(
                () -> SecurityContextHolder.getContext().getAuthentication());

        assertNull(seenAuthentication.get(WAIT_SECONDS, TimeUnit.SECONDS));
    }
}
