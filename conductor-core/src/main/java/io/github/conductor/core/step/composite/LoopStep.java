package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.exception.MaxIterationsExceededException;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A composite step that executes a body step repeatedly while a condition holds true.
 *
 * <p>Before each iteration, the predicate is evaluated against the current context.
 * If it returns {@code true}, the body step is executed. This repeats until the
 * predicate returns {@code false} or the maximum iteration count is reached.</p>
 *
 * <p>If the maximum iteration count is exceeded, a {@link MaxIterationsExceededException}
 * is thrown to prevent infinite loops.</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class LoopStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    /** Default maximum number of iterations if not specified. */
    public static final int DEFAULT_MAX_ITERATIONS = 1000;

    private final Predicate<CONTEXT> condition;
    private final IStepWorkflow<CONTEXT, OUTPUT> body;
    private final int maxIterations;
    private final String description;

    /**
     * Creates a loop step with a custom maximum iteration count and a description.
     *
     * @param condition     the predicate evaluated before each iteration
     * @param body          the step to execute on each iteration
     * @param maxIterations the maximum number of iterations allowed (must be positive)
     * @param description   an optional human-readable description for diagram labels; may be {@code null}
     * @throws IllegalArgumentException if maxIterations is not positive
     */
    public LoopStep(Predicate<CONTEXT> condition,
                    IStepWorkflow<CONTEXT, OUTPUT> body,
                    int maxIterations,
                    String description) {
        this.condition = Objects.requireNonNull(condition, "condition must not be null");
        this.body = Objects.requireNonNull(body, "body must not be null");
        if (maxIterations <= 0) {
            throw new IllegalArgumentException("maxIterations must be positive, got: " + maxIterations);
        }
        this.maxIterations = maxIterations;
        this.description = description;
    }

    /**
     * Creates a loop step with a custom maximum iteration count.
     *
     * @param condition     the predicate evaluated before each iteration
     * @param body          the step to execute on each iteration
     * @param maxIterations the maximum number of iterations allowed (must be positive)
     * @throws IllegalArgumentException if maxIterations is not positive
     */
    public LoopStep(Predicate<CONTEXT> condition,
                    IStepWorkflow<CONTEXT, OUTPUT> body,
                    int maxIterations) {
        this(condition, body, maxIterations, null);
    }

    /**
     * Creates a loop step with the default maximum iteration count ({@value #DEFAULT_MAX_ITERATIONS}).
     *
     * @param condition the predicate evaluated before each iteration
     * @param body      the step to execute on each iteration
     */
    public LoopStep(Predicate<CONTEXT> condition,
                    IStepWorkflow<CONTEXT, OUTPUT> body) {
        this(condition, body, DEFAULT_MAX_ITERATIONS, null);
    }

    @Override
    public void execute(CONTEXT context) {
        int iterations = 0;
        while (condition.test(context)) {
            if (iterations >= maxIterations) {
                throw new MaxIterationsExceededException(maxIterations);
            }
            body.execute(context);
            iterations++;
        }
    }

    /**
     * Returns the loop condition predicate.
     *
     * @return the condition
     */
    public Predicate<CONTEXT> getCondition() {
        return condition;
    }

    /**
     * Returns the body step executed on each iteration.
     *
     * @return the body step
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getBody() {
        return body;
    }

    /**
     * Returns the maximum number of iterations allowed.
     *
     * @return the max iterations
     */
    public int getMaxIterations() {
        return maxIterations;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }
}
