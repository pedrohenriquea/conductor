package io.github.conductor.core.step.composite;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RetryStepTest {

    @Test
    void shouldSucceedOnFirstAttempt() {
        Map<String, Object> ctx = new HashMap<>();
        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> c.put("done", true),
                RetryPolicy.fixed(3, Duration.ZERO)
        );

        step.execute(ctx);

        assertEquals(true, ctx.get("done"));
    }

    @Test
    void shouldRetryAndSucceedOnNthAttempt() {
        AtomicInteger attempts = new AtomicInteger(0);
        Map<String, Object> ctx = new HashMap<>();

        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> {
                    if (attempts.incrementAndGet() < 3) {
                        throw new RuntimeException("fail attempt " + attempts.get());
                    }
                    c.put("done", true);
                },
                RetryPolicy.fixed(3, Duration.ZERO)
        );

        step.execute(ctx);

        assertEquals(3, attempts.get());
        assertEquals(true, ctx.get("done"));
    }

    @Test
    void shouldThrowLastExceptionWhenAllAttemptsFail() {
        AtomicInteger attempts = new AtomicInteger(0);
        Map<String, Object> ctx = new HashMap<>();

        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> {
                    attempts.incrementAndGet();
                    throw new RuntimeException("fail #" + attempts.get());
                },
                RetryPolicy.fixed(3, Duration.ZERO)
        );

        RuntimeException ex = assertThrows(RuntimeException.class, () -> step.execute(ctx));
        assertEquals("fail #3", ex.getMessage());
        assertEquals(3, attempts.get());
    }

    @Test
    void shouldApplyExponentialBackoff() {
        AtomicInteger attempts = new AtomicInteger(0);
        Map<String, Object> ctx = new HashMap<>();

        RetryPolicy policy = RetryPolicy.exponential(4, Duration.ofMillis(10));

        // Verify delay calculation
        assertEquals(Duration.ofMillis(10), policy.delayForAttempt(0));
        assertEquals(Duration.ofMillis(20), policy.delayForAttempt(1));
        assertEquals(Duration.ofMillis(40), policy.delayForAttempt(2));
        assertEquals(Duration.ofMillis(80), policy.delayForAttempt(3));

        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> {
                    if (attempts.incrementAndGet() < 3) {
                        throw new RuntimeException("fail");
                    }
                },
                RetryPolicy.exponential(3, Duration.ofMillis(1))
        );

        step.execute(ctx);
        assertEquals(3, attempts.get());
    }

    @Test
    void shouldOnlyRetryOnSpecifiedExceptions() {
        AtomicInteger attempts = new AtomicInteger(0);
        Map<String, Object> ctx = new HashMap<>();

        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> {
                    attempts.incrementAndGet();
                    throw new IllegalStateException("not retryable");
                },
                RetryPolicy.fixed(3, Duration.ZERO)
                        .retryOn(IllegalArgumentException.class)
        );

        // IllegalStateException is NOT in retryOn list, so it should fail immediately
        assertThrows(IllegalStateException.class, () -> step.execute(ctx));
        assertEquals(1, attempts.get());
    }

    @Test
    void shouldRetryOnMatchingExceptionType() {
        AtomicInteger attempts = new AtomicInteger(0);
        Map<String, Object> ctx = new HashMap<>();

        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(
                c -> {
                    if (attempts.incrementAndGet() < 3) {
                        throw new IllegalArgumentException("retryable");
                    }
                },
                RetryPolicy.fixed(3, Duration.ZERO)
                        .retryOn(IllegalArgumentException.class)
        );

        step.execute(ctx);
        assertEquals(3, attempts.get());
    }

    @Test
    void shouldRejectNullDelegate() {
        assertThrows(NullPointerException.class, () ->
                new RetryStep<>(null, RetryPolicy.fixed(1, Duration.ZERO))
        );
    }

    @Test
    void shouldRejectNullPolicy() {
        assertThrows(NullPointerException.class, () ->
                new RetryStep<>(c -> {}, null)
        );
    }

    @Test
    void shouldRejectInvalidMaxAttempts() {
        assertThrows(IllegalArgumentException.class, () ->
                RetryPolicy.fixed(0, Duration.ZERO)
        );
    }

    @Test
    void shouldRejectNegativeDelay() {
        assertThrows(IllegalArgumentException.class, () ->
                RetryPolicy.fixed(1, Duration.ofMillis(-1))
        );
    }

    @Test
    void shouldExposeGetters() {
        RetryPolicy policy = RetryPolicy.fixed(3, Duration.ofMillis(100));
        RetryStep<Map<String, Object>, Void> step = new RetryStep<>(c -> {}, policy);

        assertNotNull(step.getDelegate());
        assertSame(policy, step.getRetryPolicy());
        assertEquals(3, policy.getMaxAttempts());
        assertEquals(Duration.ofMillis(100), policy.getBaseDelay());
        assertEquals(RetryPolicy.BackoffStrategy.FIXED, policy.getStrategy());
        assertTrue(policy.getRetryOn().isEmpty());
    }
}
