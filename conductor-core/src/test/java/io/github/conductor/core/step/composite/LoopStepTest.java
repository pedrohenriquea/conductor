package io.github.conductor.core.step.composite;

import io.github.conductor.core.exception.MaxIterationsExceededException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LoopStepTest {

    @Test
    void shouldNotExecuteBodyWhenConditionIsFalseImmediately() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("executed", false);

        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> false,
                c -> c.put("executed", true)
        );

        step.execute(ctx);

        assertEquals(false, ctx.get("executed"));
    }

    @Test
    void shouldExecuteBodyNTimes() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("counter", 0);

        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> (int) c.get("counter") < 5,
                c -> c.put("counter", (int) c.get("counter") + 1)
        );

        step.execute(ctx);

        assertEquals(5, ctx.get("counter"));
    }

    @Test
    void shouldProcessQueueUntilEmpty() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> queue = new ArrayList<>(List.of("a", "b", "c"));
        List<String> processed = new ArrayList<>();
        ctx.put("queue", queue);
        ctx.put("processed", processed);

        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> !((List<?>) c.get("queue")).isEmpty(),
                c -> {
                    @SuppressWarnings("unchecked")
                    List<String> q = (List<String>) c.get("queue");
                    @SuppressWarnings("unchecked")
                    List<String> p = (List<String>) c.get("processed");
                    p.add(q.remove(0));
                }
        );

        step.execute(ctx);

        assertTrue(queue.isEmpty());
        assertEquals(List.of("a", "b", "c"), processed);
    }

    @Test
    void shouldThrowWhenMaxIterationsExceeded() {
        Map<String, Object> ctx = new HashMap<>();

        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> true,  // always true — infinite loop
                c -> {},
                5
        );

        MaxIterationsExceededException ex = assertThrows(
                MaxIterationsExceededException.class,
                () -> step.execute(ctx)
        );

        assertEquals(5, ex.getMaxIterations());
    }

    @Test
    void shouldUseDefaultMaxIterations() {
        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> false,
                c -> {}
        );

        assertEquals(LoopStep.DEFAULT_MAX_ITERATIONS, step.getMaxIterations());
    }

    @Test
    void shouldRejectNonPositiveMaxIterations() {
        assertThrows(IllegalArgumentException.class, () ->
                new LoopStep<>(c -> false, c -> {}, 0)
        );
        assertThrows(IllegalArgumentException.class, () ->
                new LoopStep<>(c -> false, c -> {}, -1)
        );
    }

    @Test
    void shouldRejectNullCondition() {
        assertThrows(NullPointerException.class, () ->
                new LoopStep<>(null, c -> {})
        );
    }

    @Test
    void shouldRejectNullBody() {
        assertThrows(NullPointerException.class, () ->
                new LoopStep<>(c -> false, null)
        );
    }

    @Test
    void shouldExposeGetters() {
        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> false,
                c -> {},
                42
        );

        assertNotNull(step.getCondition());
        assertNotNull(step.getBody());
        assertEquals(42, step.getMaxIterations());
    }

    @Test
    void shouldExecuteExactlyMaxIterationsBeforeThrowing() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("count", 0);

        LoopStep<Map<String, Object>, Void> step = new LoopStep<>(
                c -> true,
                c -> c.put("count", (int) c.get("count") + 1),
                10
        );

        assertThrows(MaxIterationsExceededException.class, () -> step.execute(ctx));
        assertEquals(10, ctx.get("count"));
    }
}
