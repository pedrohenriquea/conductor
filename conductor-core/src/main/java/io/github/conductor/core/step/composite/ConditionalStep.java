package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A composite step that executes one of two branches based on a predicate.
 *
 * <p>At execution time, the predicate is evaluated against the current context.
 * If it returns {@code true}, the {@code trueBranch} step is executed.
 * If it returns {@code false}, the optional {@code falseBranch} step is executed
 * (if provided); otherwise, execution is a no-op.</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class ConditionalStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    private final Predicate<CONTEXT> condition;
    private final IStepWorkflow<CONTEXT, OUTPUT> trueBranch;
    private final IStepWorkflow<CONTEXT, OUTPUT> falseBranch;
    private final String description;

    /**
     * Creates a conditional step with both true and false branches and a description.
     *
     * @param condition   the predicate evaluated at execution time
     * @param trueBranch  the step to execute when the condition is {@code true}
     * @param falseBranch the step to execute when the condition is {@code false}; may be {@code null} for no-op
     * @param description an optional human-readable description for diagram labels; may be {@code null}
     */
    public ConditionalStep(Predicate<CONTEXT> condition,
                           IStepWorkflow<CONTEXT, OUTPUT> trueBranch,
                           IStepWorkflow<CONTEXT, OUTPUT> falseBranch,
                           String description) {
        this.condition = Objects.requireNonNull(condition, "condition must not be null");
        this.trueBranch = Objects.requireNonNull(trueBranch, "trueBranch must not be null");
        this.falseBranch = falseBranch;
        this.description = description;
    }

    /**
     * Creates a conditional step with both true and false branches.
     *
     * @param condition   the predicate evaluated at execution time
     * @param trueBranch  the step to execute when the condition is {@code true}
     * @param falseBranch the step to execute when the condition is {@code false}; may be {@code null} for no-op
     */
    public ConditionalStep(Predicate<CONTEXT> condition,
                           IStepWorkflow<CONTEXT, OUTPUT> trueBranch,
                           IStepWorkflow<CONTEXT, OUTPUT> falseBranch) {
        this(condition, trueBranch, falseBranch, null);
    }

    /**
     * Creates a conditional step with only a true branch.
     * When the condition is {@code false}, execution is a no-op.
     *
     * @param condition  the predicate evaluated at execution time
     * @param trueBranch the step to execute when the condition is {@code true}
     */
    public ConditionalStep(Predicate<CONTEXT> condition,
                           IStepWorkflow<CONTEXT, OUTPUT> trueBranch) {
        this(condition, trueBranch, null, null);
    }

    @Override
    public void execute(CONTEXT context) {
        if (condition.test(context)) {
            trueBranch.execute(context);
        } else if (falseBranch != null) {
            falseBranch.execute(context);
        }
    }

    /**
     * Returns the condition predicate.
     *
     * @return the condition
     */
    public Predicate<CONTEXT> getCondition() {
        return condition;
    }

    /**
     * Returns the true branch step.
     *
     * @return the true branch
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getTrueBranch() {
        return trueBranch;
    }

    /**
     * Returns the false branch step, or {@code null} if not defined.
     *
     * @return the false branch, or {@code null}
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getFalseBranch() {
        return falseBranch;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }
}
