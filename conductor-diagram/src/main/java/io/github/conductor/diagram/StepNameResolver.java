package io.github.conductor.diagram;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.annotation.StepLabel;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.ParallelStep;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;

import java.util.Objects;

/**
 * Resolves display labels for workflow steps.
 *
 * <p>Resolution priority:</p>
 * <ol>
 *   <li>If the step implements {@link IDescribableStep} and
 *       {@code getDescription()} returns a non-null value, that description is used
 *       (without any composite-type prefix).</li>
 *   <li>If the step class is annotated with {@link StepLabel}, the annotation's value is used.</li>
 *   <li>Otherwise, the class simple name is used with a composite-type prefix
 *       (e.g., {@code [Conditional]}, {@code [Retry 3x]}).</li>
 * </ol>
 *
 * <p>For wrapper steps ({@link RetryStep}, {@link TimeoutStep}, {@link SagaStep})
 * without a description, the resolver resolves the delegate's name instead of the
 * wrapper's name.</p>
 *
 * <p>Lambdas and proxies (detected by {@code $$Lambda}, {@code $Proxy}, or empty
 * simple name) receive a generic fallback label like "Step 1", "Step 2", etc.</p>
 *
 * <p>The internal counter is scoped per instance. Create a new instance for
 * each {@code analyze()} call to ensure consistent numbering.</p>
 */
public final class StepNameResolver {

    private int lambdaCounter;

    /**
     * Creates a new resolver with the counter starting at zero.
     */
    public StepNameResolver() {
        this.lambdaCounter = 0;
    }

    /**
     * Resolves the display label for a step.
     *
     * <p>Resolution order:</p>
     * <ol>
     *   <li>{@link IDescribableStep#getDescription()} if non-null</li>
     *   <li>{@link StepLabel} annotation value</li>
     *   <li>Prefix + base name (class simple name or fallback)</li>
     * </ol>
     *
     * @param step the step to resolve a label for
     * @return the resolved label string
     */
    public String resolve(IStepWorkflow<?, ?> step) {
        Objects.requireNonNull(step, "step must not be null");

        // Priority 1: IDescribableStep.getDescription() if non-null
        if (step instanceof IDescribableStep) {
            String description = ((IDescribableStep) step).getDescription();
            if (description != null) {
                return description;
            }
        }

        // For wrapper steps without description, resolve delegate name
        if (step instanceof RetryStep) {
            return resolveDelegate(((RetryStep<?, ?>) step).getDelegate());
        }
        if (step instanceof TimeoutStep) {
            return resolveDelegate(((TimeoutStep<?, ?>) step).getDelegate());
        }
        if (step instanceof SagaStep) {
            return resolveDelegate(((SagaStep<?, ?>) step).getAction());
        }

        // Priority 2: @StepLabel annotation
        StepLabel label = step.getClass().getAnnotation(StepLabel.class);
        if (label != null) {
            return label.value();
        }

        // Priority 3: prefix + base name (original behavior)
        String prefix = resolvePrefix(step);
        String baseName = resolveBaseName(step);

        if (prefix.isEmpty()) {
            return baseName;
        }
        return prefix + " " + baseName;
    }

    /**
     * Resolves the display label for a delegate step (used by wrapper steps
     * like RetryStep, TimeoutStep, SagaStep when they have no description).
     *
     * @param delegate the delegate step
     * @return the resolved label
     */
    private String resolveDelegate(IStepWorkflow<?, ?> delegate) {
        // Check delegate description
        if (delegate instanceof IDescribableStep) {
            String desc = ((IDescribableStep) delegate).getDescription();
            if (desc != null) {
                return desc;
            }
        }
        // Check delegate annotation
        StepLabel label = delegate.getClass().getAnnotation(StepLabel.class);
        if (label != null) {
            return label.value();
        }
        // Delegate may itself be a composite step, resolve normally
        if (delegate instanceof ConditionalStep || delegate instanceof LoopStep
                || delegate instanceof ParallelStep || delegate instanceof RetryStep
                || delegate instanceof TimeoutStep || delegate instanceof SagaStep) {
            return resolve(delegate);
        }
        return resolveBaseName(delegate);
    }

    private String resolvePrefix(IStepWorkflow<?, ?> step) {
        if (step instanceof ConditionalStep) {
            return "[Conditional]";
        }
        if (step instanceof LoopStep) {
            return "[Loop]";
        }
        if (step instanceof ParallelStep) {
            return "[Parallel]";
        }
        if (step instanceof RetryStep) {
            int maxAttempts = ((RetryStep<?, ?>) step).getRetryPolicy().getMaxAttempts();
            return "[Retry " + maxAttempts + "x]";
        }
        if (step instanceof TimeoutStep) {
            long seconds = ((TimeoutStep<?, ?>) step).getTimeout().getSeconds();
            return "[Timeout " + seconds + "s]";
        }
        if (step instanceof SagaStep) {
            return "[Saga]";
        }
        return "";
    }

    private String resolveBaseName(IStepWorkflow<?, ?> step) {
        String simpleName = step.getClass().getSimpleName();
        if (isLambdaOrProxy(simpleName)) {
            lambdaCounter++;
            return "Step " + lambdaCounter;
        }
        // Check @StepLabel on the step class
        StepLabel label = step.getClass().getAnnotation(StepLabel.class);
        if (label != null) {
            return label.value();
        }
        return simpleName;
    }

    /**
     * Checks whether the given simple class name indicates a lambda or proxy.
     *
     * @param simpleName the simple name of the class
     * @return {@code true} if it looks like a lambda or proxy
     */
    static boolean isLambdaOrProxy(String simpleName) {
        return simpleName == null
                || simpleName.isEmpty()
                || simpleName.contains("$$Lambda")
                || simpleName.contains("$Proxy");
    }
}
