package io.github.conductor.core;

/**
 * Represents a single step in a workflow pipeline.
 *
 * <p>Each step receives the current execution context, performs its logic,
 * and may modify the context or produce side effects. Steps are executed
 * sequentially by the {@link Workflow} orchestrator.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public interface IStepWorkflow<CONTEXT, OUTPUT> {

    /**
     * Executes this step's logic using the provided context.
     *
     * @param context the shared workflow context
     */
    void execute(CONTEXT context);
}
