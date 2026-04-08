package io.github.conductor.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Orchestrates the sequential execution of workflow steps.
 *
 * <p>A {@code Workflow} is built via its fluent {@link Builder} API,
 * which allows adding steps in order. Once built, calling {@link #run(Object)}
 * will create a context from the input, execute each step sequentially,
 * and convert the final context into the output.</p>
 *
 * <p>This class is immutable and thread-safe once constructed.</p>
 *
 * @param <INPUT>   the type of the initial input to the workflow
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class Workflow<INPUT, CONTEXT, OUTPUT> {

    private final IWorkflow<INPUT, CONTEXT, OUTPUT> definition;
    private final List<IStepWorkflow<CONTEXT, OUTPUT>> steps;

    private Workflow(IWorkflow<INPUT, CONTEXT, OUTPUT> definition,
                     List<IStepWorkflow<CONTEXT, OUTPUT>> steps) {
        this.definition = Objects.requireNonNull(definition, "definition must not be null");
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
    }

    /**
     * Executes the workflow: creates a context from the input, runs all steps
     * sequentially, and returns the output.
     *
     * @param input the workflow input
     * @return the workflow output produced after all steps have executed
     */
    public OUTPUT run(INPUT input) {
        CONTEXT context = definition.createContext(input);
        for (IStepWorkflow<CONTEXT, OUTPUT> step : steps) {
            step.execute(context);
        }
        return definition.buildOutput(context);
    }

    /**
     * Returns the list of steps in this workflow, in execution order.
     *
     * @return an unmodifiable list of steps
     */
    public List<IStepWorkflow<CONTEXT, OUTPUT>> getSteps() {
        return steps;
    }

    /**
     * Creates a new builder for constructing a {@code Workflow}.
     *
     * @param definition the workflow definition that provides context creation and output building
     * @param <I> input type
     * @param <C> context type
     * @param <O> output type
     * @return a new builder instance
     */
    public static <I, C, O> Builder<I, C, O> builder(IWorkflow<I, C, O> definition) {
        return new Builder<>(definition);
    }

    /**
     * Fluent builder for constructing {@link Workflow} instances.
     *
     * @param <INPUT>   the type of the initial input to the workflow
     * @param <CONTEXT> the type of the shared mutable context passed between steps
     * @param <OUTPUT>  the type of the final workflow output
     */
    public static final class Builder<INPUT, CONTEXT, OUTPUT> {

        private final IWorkflow<INPUT, CONTEXT, OUTPUT> definition;
        private final List<IStepWorkflow<CONTEXT, OUTPUT>> steps = new ArrayList<>();

        private Builder(IWorkflow<INPUT, CONTEXT, OUTPUT> definition) {
            this.definition = Objects.requireNonNull(definition, "definition must not be null");
        }

        /**
         * Adds a step to the workflow. Steps are executed in the order they are added.
         *
         * @param step the step to add
         * @return this builder for method chaining
         */
        public Builder<INPUT, CONTEXT, OUTPUT> addStep(IStepWorkflow<CONTEXT, OUTPUT> step) {
            Objects.requireNonNull(step, "step must not be null");
            this.steps.add(step);
            return this;
        }

        /**
         * Builds the workflow with the configured steps.
         *
         * @return a new immutable {@link Workflow} instance
         * @throws IllegalStateException if no steps have been added
         */
        public Workflow<INPUT, CONTEXT, OUTPUT> build() {
            if (steps.isEmpty()) {
                throw new IllegalStateException("Workflow must have at least one step");
            }
            return new Workflow<>(definition, steps);
        }
    }
}
