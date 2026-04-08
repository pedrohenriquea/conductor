package io.github.conductor.core.step.composite;

import io.github.conductor.core.exception.TimeoutStepException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TimeoutStepTest {

    @Test
    void shouldCompleteWithinTimeout() {
        Map<String, Object> ctx = new HashMap<>();

        TimeoutStep<Map<String, Object>, Void> step = new TimeoutStep<>(
                c -> c.put("done", true),
                Duration.ofSeconds(5)
        );

        step.execute(ctx);

        assertEquals(true, ctx.get("done"));
    }

    @Test
    void shouldThrowTimeoutStepExceptionWhenExceeded() {
        Map<String, Object> ctx = new HashMap<>();

        TimeoutStep<Map<String, Object>, Void> step = new TimeoutStep<>(
                c -> {
                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                },
                Duration.ofMillis(50)
        );

        TimeoutStepException ex = assertThrows(TimeoutStepException.class, () -> step.execute(ctx));
        assertEquals(Duration.ofMillis(50), ex.getTimeout());
    }

    @Test
    void shouldPropagateOriginalExceptionNotTimeout() {
        Map<String, Object> ctx = new HashMap<>();

        TimeoutStep<Map<String, Object>, Void> step = new TimeoutStep<>(
                c -> { throw new IllegalStateException("step failed"); },
                Duration.ofSeconds(5)
        );

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> step.execute(ctx));
        assertEquals("step failed", ex.getMessage());
    }

    @Test
    void shouldRejectNullDelegate() {
        assertThrows(NullPointerException.class, () ->
                new TimeoutStep<>(null, Duration.ofSeconds(1))
        );
    }

    @Test
    void shouldRejectNullDuration() {
        assertThrows(NullPointerException.class, () ->
                new TimeoutStep<>(c -> {}, null)
        );
    }

    @Test
    void shouldRejectZeroDuration() {
        assertThrows(IllegalArgumentException.class, () ->
                new TimeoutStep<>(c -> {}, Duration.ZERO)
        );
    }

    @Test
    void shouldRejectNegativeDuration() {
        assertThrows(IllegalArgumentException.class, () ->
                new TimeoutStep<>(c -> {}, Duration.ofMillis(-1))
        );
    }

    @Test
    void shouldExposeGetters() {
        TimeoutStep<Map<String, Object>, Void> step = new TimeoutStep<>(
                c -> {}, Duration.ofSeconds(3)
        );

        assertNotNull(step.getDelegate());
        assertEquals(Duration.ofSeconds(3), step.getTimeout());
    }
}
