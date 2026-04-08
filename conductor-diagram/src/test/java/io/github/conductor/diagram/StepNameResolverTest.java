package io.github.conductor.diagram;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.annotation.StepLabel;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.ParallelStep;
import io.github.conductor.core.step.composite.RetryPolicy;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StepNameResolverTest {

    private StepNameResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new StepNameResolver();
    }

    @Test
    void shouldReturnSimpleNameForConcreteClass() {
        IStepWorkflow<String, String> step = new MyConcreteStep();
        assertEquals("MyConcreteStep", resolver.resolve(step));
    }

    @Test
    void shouldReturnFallbackForLambda() {
        IStepWorkflow<String, String> step = ctx -> {};
        String result = resolver.resolve(step);
        assertEquals("Step 1", result);
    }

    @Test
    void shouldIncrementCounterForMultipleLambdas() {
        IStepWorkflow<String, String> step1 = ctx -> {};
        IStepWorkflow<String, String> step2 = ctx -> {};
        assertEquals("Step 1", resolver.resolve(step1));
        assertEquals("Step 2", resolver.resolve(step2));
    }

    @Test
    void shouldPrefixConditionalStep() {
        IStepWorkflow<String, String> inner = new MyConcreteStep();
        ConditionalStep<String, String> step = new ConditionalStep<>(ctx -> true, inner);
        String result = resolver.resolve(step);
        assertEquals("[Conditional] ConditionalStep", result);
    }

    @Test
    void shouldPrefixLoopStep() {
        IStepWorkflow<String, String> inner = new MyConcreteStep();
        LoopStep<String, String> step = new LoopStep<>(ctx -> false, inner, 10);
        String result = resolver.resolve(step);
        assertEquals("[Loop] LoopStep", result);
    }

    @Test
    void shouldPrefixParallelStep() {
        IStepWorkflow<String, String> inner = new MyConcreteStep();
        ParallelStep<String, String> step = new ParallelStep<>(List.of(inner));
        String result = resolver.resolve(step);
        assertEquals("[Parallel] ParallelStep", result);
    }

    @Test
    void shouldResolveDelegateNameForRetryStepWithoutDescription() {
        IStepWorkflow<String, String> inner = new MyConcreteStep();
        RetryStep<String, String> step = new RetryStep<>(inner, RetryPolicy.fixed(3, Duration.ofMillis(100)));
        String result = resolver.resolve(step);
        assertEquals("MyConcreteStep", result);
    }

    @Test
    void shouldResolveDelegateNameForTimeoutStepWithoutDescription() {
        IStepWorkflow<String, String> inner = new MyConcreteStep();
        TimeoutStep<String, String> step = new TimeoutStep<>(inner, Duration.ofSeconds(5));
        String result = resolver.resolve(step);
        assertEquals("MyConcreteStep", result);
    }

    @Test
    void shouldResolveDelegateNameForSagaStepWithoutDescription() {
        IStepWorkflow<String, String> action = new MyConcreteStep();
        IStepWorkflow<String, String> compensation = new MyConcreteStep();
        SagaStep<String, String> step = new SagaStep<>(action, compensation);
        String result = resolver.resolve(step);
        assertEquals("MyConcreteStep", result);
    }

    @Test
    void shouldThrowOnNullStep() {
        assertThrows(NullPointerException.class, () -> resolver.resolve(null));
    }

    @Test
    void shouldDetectLambdaByClassName() {
        assertTrue(StepNameResolver.isLambdaOrProxy("Foo$$Lambda$1/0x12345"));
        assertTrue(StepNameResolver.isLambdaOrProxy("$Proxy123"));
        assertTrue(StepNameResolver.isLambdaOrProxy(""));
        assertTrue(StepNameResolver.isLambdaOrProxy(null));
        assertFalse(StepNameResolver.isLambdaOrProxy("MyStep"));
    }

    // --- @StepLabel annotation tests ---

    @Test
    void shouldResolveStepLabelAnnotationValue() {
        IStepWorkflow<String, String> step = new LabeledStep();
        assertEquals("My Labeled Step", resolver.resolve(step));
    }

    @Test
    void shouldPreferDescriptionOverStepLabel() {
        // A step that has both @StepLabel and IDescribableStep
        IStepWorkflow<String, String> step = new LabeledAndDescribedStep("Description wins");
        assertEquals("Description wins", resolver.resolve(step));
    }

    @Test
    void shouldFallbackToSimpleNameWhenNoLabelNorDescription() {
        IStepWorkflow<String, String> step = new MyConcreteStep();
        assertEquals("MyConcreteStep", resolver.resolve(step));
    }

    @Test
    void shouldFallbackToStepNForLambdaWithoutLabelNorDescription() {
        IStepWorkflow<String, String> step = ctx -> {};
        assertEquals("Step 1", resolver.resolve(step));
    }

    // --- Composite step description tests ---

    @Test
    void shouldResolveConditionalStepWithDescriptionWithoutPrefix() {
        ConditionalStep<String, String> step = new ConditionalStep<>(
                ctx -> true, new MyConcreteStep(), new MyConcreteStep(), "Estoque disponivel");
        assertEquals("Estoque disponivel", resolver.resolve(step));
    }

    @Test
    void shouldResolveLoopStepWithDescriptionWithoutPrefix() {
        LoopStep<String, String> step = new LoopStep<>(
                ctx -> false, new MyConcreteStep(), 10, "Rastreio pendente");
        assertEquals("Rastreio pendente", resolver.resolve(step));
    }

    @Test
    void shouldResolveRetryStepWithDescription() {
        RetryStep<String, String> step = new RetryStep<>(
                new MyConcreteStep(), RetryPolicy.fixed(3, Duration.ofMillis(100)), "Custom retry label");
        assertEquals("Custom retry label", resolver.resolve(step));
    }

    @Test
    void shouldResolveTimeoutStepWithDescription() {
        TimeoutStep<String, String> step = new TimeoutStep<>(
                new MyConcreteStep(), Duration.ofSeconds(5), "Custom timeout label");
        assertEquals("Custom timeout label", resolver.resolve(step));
    }

    @Test
    void shouldResolveSagaStepWithDescription() {
        SagaStep<String, String> step = new SagaStep<>(
                new MyConcreteStep(), new MyConcreteStep(), "Custom saga label");
        assertEquals("Custom saga label", resolver.resolve(step));
    }

    // --- Wrapper step delegate with @StepLabel ---

    @Test
    void shouldResolveRetryDelegateStepLabelWhenWrapperHasNoDescription() {
        RetryStep<String, String> step = new RetryStep<>(
                new LabeledStep(), RetryPolicy.fixed(3, Duration.ofMillis(100)));
        assertEquals("My Labeled Step", resolver.resolve(step));
    }

    @Test
    void shouldResolveTimeoutDelegateStepLabelWhenWrapperHasNoDescription() {
        TimeoutStep<String, String> step = new TimeoutStep<>(
                new LabeledStep(), Duration.ofSeconds(5));
        assertEquals("My Labeled Step", resolver.resolve(step));
    }

    // --- Test helpers ---

    static class MyConcreteStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {
            // no-op
        }
    }

    @StepLabel("My Labeled Step")
    static class LabeledStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {
            // no-op
        }
    }

    @StepLabel("Label from annotation")
    static class LabeledAndDescribedStep implements IStepWorkflow<String, String>, IDescribableStep {
        private final String description;

        LabeledAndDescribedStep(String description) {
            this.description = description;
        }

        @Override
        public void execute(String context) {
            // no-op
        }

        @Override
        public String getDescription() {
            return description;
        }
    }
}
