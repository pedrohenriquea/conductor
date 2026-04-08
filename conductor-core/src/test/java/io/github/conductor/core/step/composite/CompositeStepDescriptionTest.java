package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests that all composite steps correctly implement IDescribableStep
 * with both description and null-description constructors.
 */
class CompositeStepDescriptionTest {

    static class DummyStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    // --- ConditionalStep ---

    @Test
    void shouldReturnDescriptionFromConditionalStepWhenProvided() {
        ConditionalStep<String, String> step = new ConditionalStep<>(
                ctx -> true, new DummyStep(), new DummyStep(), "Estoque disponivel");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Estoque disponivel", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromConditionalStepWithOldConstructor() {
        ConditionalStep<String, String> step = new ConditionalStep<>(
                ctx -> true, new DummyStep(), new DummyStep());
        assertNull(step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromConditionalStepWithTrueBranchOnly() {
        ConditionalStep<String, String> step = new ConditionalStep<>(
                ctx -> true, new DummyStep());
        assertNull(step.getDescription());
    }

    @Test
    void shouldPreserveConditionalBehaviorWithDescription() {
        StringBuilder sb = new StringBuilder();
        ConditionalStep<String, String> step = new ConditionalStep<>(
                ctx -> true,
                (IStepWorkflow<String, String>) ctx -> sb.append("true"),
                (IStepWorkflow<String, String>) ctx -> sb.append("false"),
                "test description");
        step.execute("ctx");
        assertEquals("true", sb.toString());
    }

    // --- LoopStep ---

    @Test
    void shouldReturnDescriptionFromLoopStepWhenProvided() {
        LoopStep<String, String> step = new LoopStep<>(
                ctx -> false, new DummyStep(), 10, "Rastreio pendente");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Rastreio pendente", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromLoopStepWithOldConstructor() {
        LoopStep<String, String> step = new LoopStep<>(ctx -> false, new DummyStep(), 10);
        assertNull(step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromLoopStepWithDefaultMaxIterations() {
        LoopStep<String, String> step = new LoopStep<>(ctx -> false, new DummyStep());
        assertNull(step.getDescription());
    }

    // --- ParallelStep ---

    @Test
    void shouldReturnDescriptionFromParallelStepWhenProvided() {
        ParallelStep<String, String> step = new ParallelStep<>(
                List.of(new DummyStep()), JoinStrategy.ALL,
                java.util.concurrent.ForkJoinPool.commonPool(), "Parallel processing");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Parallel processing", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromParallelStepWithOldConstructors() {
        ParallelStep<String, String> step1 = new ParallelStep<>(List.of(new DummyStep()));
        assertNull(step1.getDescription());

        ParallelStep<String, String> step2 = new ParallelStep<>(
                List.of(new DummyStep()), JoinStrategy.ALL);
        assertNull(step2.getDescription());

        ParallelStep<String, String> step3 = new ParallelStep<>(
                List.of(new DummyStep()), JoinStrategy.ALL,
                java.util.concurrent.ForkJoinPool.commonPool());
        assertNull(step3.getDescription());
    }

    // --- RetryStep ---

    @Test
    void shouldReturnDescriptionFromRetryStepWhenProvided() {
        RetryStep<String, String> step = new RetryStep<>(
                new DummyStep(), RetryPolicy.fixed(3, Duration.ofMillis(100)), "Retry emissao NF");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Retry emissao NF", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromRetryStepWithOldConstructor() {
        RetryStep<String, String> step = new RetryStep<>(
                new DummyStep(), RetryPolicy.fixed(3, Duration.ofMillis(100)));
        assertNull(step.getDescription());
    }

    // --- TimeoutStep ---

    @Test
    void shouldReturnDescriptionFromTimeoutStepWhenProvided() {
        TimeoutStep<String, String> step = new TimeoutStep<>(
                new DummyStep(), Duration.ofSeconds(5), "Timeout logistica");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Timeout logistica", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromTimeoutStepWithOldConstructors() {
        TimeoutStep<String, String> step1 = new TimeoutStep<>(
                new DummyStep(), Duration.ofSeconds(5));
        assertNull(step1.getDescription());
    }

    // --- SagaStep ---

    @Test
    void shouldReturnDescriptionFromSagaStepWhenProvided() {
        SagaStep<String, String> step = new SagaStep<>(
                new DummyStep(), new DummyStep(), "Debitar com compensacao");
        assertInstanceOf(IDescribableStep.class, step);
        assertEquals("Debitar com compensacao", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromSagaStepWithOldConstructor() {
        SagaStep<String, String> step = new SagaStep<>(new DummyStep(), new DummyStep());
        assertNull(step.getDescription());
    }

    // --- Verify all implement IDescribableStep ---

    @Test
    void shouldAllCompositeStepsImplementIDescribableStep() {
        assertTrue(IDescribableStep.class.isAssignableFrom(ConditionalStep.class));
        assertTrue(IDescribableStep.class.isAssignableFrom(LoopStep.class));
        assertTrue(IDescribableStep.class.isAssignableFrom(ParallelStep.class));
        assertTrue(IDescribableStep.class.isAssignableFrom(RetryStep.class));
        assertTrue(IDescribableStep.class.isAssignableFrom(TimeoutStep.class));
        assertTrue(IDescribableStep.class.isAssignableFrom(SagaStep.class));
    }
}
