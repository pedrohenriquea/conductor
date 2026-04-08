package io.github.conductor.core.step.composite;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConditionalStepTest {

    @Test
    void shouldExecuteTrueBranchWhenConditionIsTrue() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("value", 200);

        ConditionalStep<Map<String, Object>, Void> step = new ConditionalStep<>(
                c -> (int) c.get("value") > 100,
                c -> c.put("branch", "true"),
                c -> c.put("branch", "false")
        );

        step.execute(ctx);

        assertEquals("true", ctx.get("branch"));
    }

    @Test
    void shouldExecuteFalseBranchWhenConditionIsFalse() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("value", 50);

        ConditionalStep<Map<String, Object>, Void> step = new ConditionalStep<>(
                c -> (int) c.get("value") > 100,
                c -> c.put("branch", "true"),
                c -> c.put("branch", "false")
        );

        step.execute(ctx);

        assertEquals("false", ctx.get("branch"));
    }

    @Test
    void shouldBeNoOpWhenConditionIsFalseAndNoFalseBranch() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("value", 50);

        ConditionalStep<Map<String, Object>, Void> step = new ConditionalStep<>(
                c -> (int) c.get("value") > 100,
                c -> c.put("branch", "true")
        );

        step.execute(ctx);

        assertNull(ctx.get("branch"));
    }

    @Test
    void shouldRejectNullCondition() {
        assertThrows(NullPointerException.class, () ->
                new ConditionalStep<>(null, c -> {})
        );
    }

    @Test
    void shouldRejectNullTrueBranch() {
        assertThrows(NullPointerException.class, () ->
                new ConditionalStep<>(c -> true, null)
        );
    }

    @Test
    void shouldExposeGetters() {
        ConditionalStep<Map<String, Object>, Void> step = new ConditionalStep<>(
                c -> true,
                c -> {},
                c -> {}
        );

        assertNotNull(step.getCondition());
        assertNotNull(step.getTrueBranch());
        assertNotNull(step.getFalseBranch());
    }

    @Test
    void shouldReturnNullFalseBranchWhenNotProvided() {
        ConditionalStep<Map<String, Object>, Void> step = new ConditionalStep<>(
                c -> true,
                c -> {}
        );

        assertNull(step.getFalseBranch());
    }

    @Test
    void shouldBeComposableInsideWorkflow() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("score", 85);

        // Nested conditional: score >= 90 -> "A", score >= 80 -> "B", else "C"
        ConditionalStep<Map<String, Object>, Void> inner = new ConditionalStep<>(
                c -> (int) c.get("score") >= 80,
                c -> c.put("grade", "B"),
                c -> c.put("grade", "C")
        );

        ConditionalStep<Map<String, Object>, Void> outer = new ConditionalStep<>(
                c -> (int) c.get("score") >= 90,
                c -> c.put("grade", "A"),
                inner
        );

        outer.execute(ctx);

        assertEquals("B", ctx.get("grade"));
    }
}
