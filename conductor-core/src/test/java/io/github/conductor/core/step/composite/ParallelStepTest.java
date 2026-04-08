package io.github.conductor.core.step.composite;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ParallelStepTest {

    @Test
    void shouldExecuteAllBranchesWithStrategyAll() throws InterruptedException {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(3);

        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(List.of(
                c -> { c.put("a", true); latch.countDown(); },
                c -> { c.put("b", true); latch.countDown(); },
                c -> { c.put("c", true); latch.countDown(); }
        ), JoinStrategy.ALL);

        step.execute(ctx);

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals(true, ctx.get("a"));
        assertEquals(true, ctx.get("b"));
        assertEquals(true, ctx.get("c"));
    }

    @Test
    void shouldReturnOnFirstCompletionWithStrategyAny() throws InterruptedException {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        AtomicBoolean fastDone = new AtomicBoolean(false);

        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(List.of(
                c -> { c.put("fast", true); fastDone.set(true); },
                c -> {
                    try { Thread.sleep(5000); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    c.put("slow", true);
                }
        ), JoinStrategy.ANY);

        step.execute(ctx);

        assertTrue(fastDone.get());
        assertEquals(true, ctx.get("fast"));
    }

    @Test
    void shouldPropagateExceptionFromBranch() {
        Map<String, Object> ctx = new ConcurrentHashMap<>();

        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(List.of(
                c -> { throw new IllegalStateException("branch failed"); }
        ), JoinStrategy.ALL);

        assertThrows(IllegalStateException.class, () -> step.execute(ctx));
    }

    @Test
    void shouldRejectNullSteps() {
        assertThrows(NullPointerException.class, () ->
                new ParallelStep<>(null, JoinStrategy.ALL)
        );
    }

    @Test
    void shouldRejectEmptySteps() {
        assertThrows(IllegalArgumentException.class, () ->
                new ParallelStep<>(Collections.emptyList(), JoinStrategy.ALL)
        );
    }

    @Test
    void shouldRejectNullStrategy() {
        assertThrows(NullPointerException.class, () ->
                new ParallelStep<>(List.of(c -> {}), null)
        );
    }

    @Test
    void shouldUseCustomExecutor() {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        AtomicReference<String> threadName = new AtomicReference<>();
        Executor customExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "custom-executor-thread");
            return t;
        });

        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(
                List.of(c -> threadName.set(Thread.currentThread().getName())),
                JoinStrategy.ALL,
                customExecutor
        );

        step.execute(ctx);

        assertEquals("custom-executor-thread", threadName.get());
    }

    @Test
    void shouldExposeGetters() {
        Executor exec = Executors.newSingleThreadExecutor();
        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(
                List.of(c -> {}, c -> {}),
                JoinStrategy.ANY,
                exec
        );

        assertEquals(2, step.getSteps().size());
        assertEquals(JoinStrategy.ANY, step.getJoinStrategy());
        assertSame(exec, step.getExecutor());
    }

    @Test
    void shouldReturnUnmodifiableStepList() {
        ParallelStep<Map<String, Object>, Void> step = new ParallelStep<>(
                List.of(c -> {}), JoinStrategy.ALL
        );

        assertThrows(UnsupportedOperationException.class, () -> step.getSteps().add(c -> {}));
    }
}
