package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * A composite step that pairs an action with a compensating step for saga-style rollback.
 *
 * <p>When executed, the action step runs normally. If a later step in the workflow
 * fails, the compensation step should be called to undo this step's effects.</p>
 *
 * <p>Use {@link SagaStep#executeSagaWorkflow(Object, List)} to run a list of steps
 * with automatic saga compensation on failure. Only steps that are {@code SagaStep}
 * instances contribute compensators; regular steps are executed normally.</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class SagaStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    private final IStepWorkflow<CONTEXT, OUTPUT> action;
    private final IStepWorkflow<CONTEXT, OUTPUT> compensation;
    private final String description;

    /**
     * Creates a saga step pairing an action with its compensator and a description.
     *
     * @param action       the primary step to execute
     * @param compensation the step to execute if rollback is needed
     * @param description  an optional human-readable description for diagram labels; may be {@code null}
     */
    public SagaStep(IStepWorkflow<CONTEXT, OUTPUT> action,
                    IStepWorkflow<CONTEXT, OUTPUT> compensation,
                    String description) {
        this.action = Objects.requireNonNull(action, "action must not be null");
        this.compensation = Objects.requireNonNull(compensation, "compensation must not be null");
        this.description = description;
    }

    /**
     * Creates a saga step pairing an action with its compensator.
     *
     * @param action       the primary step to execute
     * @param compensation the step to execute if rollback is needed
     */
    public SagaStep(IStepWorkflow<CONTEXT, OUTPUT> action,
                    IStepWorkflow<CONTEXT, OUTPUT> compensation) {
        this(action, compensation, null);
    }

    /**
     * Executes the action step. The compensation is not executed here —
     * it is only invoked during saga rollback via {@link #executeSagaWorkflow}.
     *
     * @param context the shared workflow context
     */
    @Override
    public void execute(CONTEXT context) {
        action.execute(context);
    }

    /**
     * Returns the action step.
     *
     * @return the action
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getAction() {
        return action;
    }

    /**
     * Returns the compensation step.
     *
     * @return the compensation
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getCompensation() {
        return compensation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }

    /**
     * Executes a list of steps with saga-style compensation.
     *
     * <p>Steps are executed in order. For each {@code SagaStep} that completes
     * successfully, its compensator is pushed onto a LIFO stack. If any step
     * throws an exception, all accumulated compensators are executed in reverse
     * order, then the original exception is rethrown.</p>
     *
     * <p>If a compensator itself fails, its exception is suppressed on the
     * original exception and the remaining compensators continue to execute.</p>
     *
     * @param context the shared workflow context
     * @param steps   the list of steps to execute (may contain SagaStep and regular steps)
     * @param <C>     context type
     * @param <O>     output type
     * @throws RuntimeException the original exception with compensator failures as suppressed
     */
    @SuppressWarnings("unchecked")
    public static <C, O> void executeSagaWorkflow(C context, List<IStepWorkflow<C, O>> steps) {
        Deque<IStepWorkflow<C, O>> compensators = new ArrayDeque<>();
        try {
            for (IStepWorkflow<C, O> step : steps) {
                step.execute(context);
                if (step instanceof SagaStep) {
                    compensators.push(((SagaStep<C, O>) step).getCompensation());
                }
            }
        } catch (Exception e) {
            compensate(context, compensators, e);
            throw rethrow(e);
        }
    }

    private static <C, O> void compensate(C context, Deque<IStepWorkflow<C, O>> compensators,
                                           Exception originalException) {
        for (IStepWorkflow<C, O> compensator : compensators) {
            try {
                compensator.execute(context);
            } catch (Exception compensationError) {
                originalException.addSuppressed(compensationError);
            }
        }
    }

    private static RuntimeException rethrow(Exception e) {
        if (e instanceof RuntimeException) {
            return (RuntimeException) e;
        }
        return new RuntimeException(e);
    }
}
