package io.github.conductor.core.step.composite;

import io.github.conductor.core.IStepWorkflow;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SagaStepTest {

    @Test
    void shouldExecuteActionWithoutCompensationOnSuccess() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga = new SagaStep<>(
                c -> log.add("action"),
                c -> log.add("compensate")
        );

        List<IStepWorkflow<Map<String, Object>, Void>> steps = List.of(saga);
        SagaStep.executeSagaWorkflow(ctx, steps);

        assertEquals(List.of("action"), log);
    }

    @Test
    void shouldCompensateInLifoOrderOnFailure() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga1 = new SagaStep<>(
                c -> log.add("action1"),
                c -> log.add("compensate1")
        );
        SagaStep<Map<String, Object>, Void> saga2 = new SagaStep<>(
                c -> log.add("action2"),
                c -> log.add("compensate2")
        );
        IStepWorkflow<Map<String, Object>, Void> failingStep = c -> {
            throw new RuntimeException("step3 failed");
        };

        List<IStepWorkflow<Map<String, Object>, Void>> steps = List.of(saga1, saga2, failingStep);

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                SagaStep.executeSagaWorkflow(ctx, steps)
        );

        assertEquals("step3 failed", ex.getMessage());
        // Actions executed in order, compensations in reverse
        assertEquals(List.of("action1", "action2", "compensate2", "compensate1"), log);
    }

    @Test
    void shouldOnlyCompensateSuccessfulSagaSteps() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga1 = new SagaStep<>(
                c -> log.add("action1"),
                c -> log.add("compensate1")
        );
        SagaStep<Map<String, Object>, Void> failingSaga = new SagaStep<>(
                c -> { log.add("action2-fail"); throw new RuntimeException("saga2 failed"); },
                c -> log.add("compensate2")
        );

        List<IStepWorkflow<Map<String, Object>, Void>> steps = List.of(saga1, failingSaga);

        assertThrows(RuntimeException.class, () ->
                SagaStep.executeSagaWorkflow(ctx, steps)
        );

        // saga2 failed during action, so its compensator is NOT added (it wasn't pushed before the throw)
        // Only saga1 should be compensated
        assertEquals(List.of("action1", "action2-fail", "compensate1"), log);
    }

    @Test
    void shouldContinueCompensatingWhenCompensatorFails() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga1 = new SagaStep<>(
                c -> log.add("action1"),
                c -> log.add("compensate1")
        );
        SagaStep<Map<String, Object>, Void> saga2 = new SagaStep<>(
                c -> log.add("action2"),
                c -> { log.add("compensate2-fail"); throw new RuntimeException("comp2 failed"); }
        );
        IStepWorkflow<Map<String, Object>, Void> failingStep = c -> {
            throw new RuntimeException("step3 failed");
        };

        List<IStepWorkflow<Map<String, Object>, Void>> steps = List.of(saga1, saga2, failingStep);

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                SagaStep.executeSagaWorkflow(ctx, steps)
        );

        // Both compensators run even though saga2's compensator failed
        assertEquals(List.of("action1", "action2", "compensate2-fail", "compensate1"), log);
        // Original exception has the compensator failure as suppressed
        assertEquals(1, ex.getSuppressed().length);
        assertEquals("comp2 failed", ex.getSuppressed()[0].getMessage());
    }

    @Test
    void shouldWorkWithMixOfSagaAndRegularSteps() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga1 = new SagaStep<>(
                c -> log.add("saga-action"),
                c -> log.add("saga-compensate")
        );
        IStepWorkflow<Map<String, Object>, Void> regular = c -> log.add("regular");
        IStepWorkflow<Map<String, Object>, Void> failing = c -> {
            throw new RuntimeException("fail");
        };

        List<IStepWorkflow<Map<String, Object>, Void>> steps = List.of(saga1, regular, failing);

        assertThrows(RuntimeException.class, () ->
                SagaStep.executeSagaWorkflow(ctx, steps)
        );

        // Regular step has no compensator — only saga1 is compensated
        assertEquals(List.of("saga-action", "regular", "saga-compensate"), log);
    }

    @Test
    void shouldRejectNullAction() {
        assertThrows(NullPointerException.class, () ->
                new SagaStep<>(null, c -> {})
        );
    }

    @Test
    void shouldRejectNullCompensation() {
        assertThrows(NullPointerException.class, () ->
                new SagaStep<>(c -> {}, null)
        );
    }

    @Test
    void shouldExposeGetters() {
        IStepWorkflow<Map<String, Object>, Void> action = c -> {};
        IStepWorkflow<Map<String, Object>, Void> comp = c -> {};
        SagaStep<Map<String, Object>, Void> saga = new SagaStep<>(action, comp);

        assertSame(action, saga.getAction());
        assertSame(comp, saga.getCompensation());
    }

    @Test
    void shouldExecuteActionDirectlyWhenUsedAsRegularStep() {
        Map<String, Object> ctx = new HashMap<>();
        List<String> log = new ArrayList<>();

        SagaStep<Map<String, Object>, Void> saga = new SagaStep<>(
                c -> log.add("action"),
                c -> log.add("compensate")
        );

        // When used as a regular step (not via executeSagaWorkflow), only action runs
        saga.execute(ctx);
        assertEquals(List.of("action"), log);
    }
}
