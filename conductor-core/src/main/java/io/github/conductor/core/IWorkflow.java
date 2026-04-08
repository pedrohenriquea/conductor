package io.github.conductor.core;

/**
 * Defines a complete workflow composed of ordered steps.
 *
 * <p>Implementations of this interface declare how input is transformed
 * into a context, which steps to execute, and how the context is
 * converted into the final output.</p>
 *
 * @param <INPUT>   the type of the initial input to the workflow
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public interface IWorkflow<INPUT, CONTEXT, OUTPUT> {

    /**
     * Creates an initial context from the workflow input.
     *
     * @param input the workflow input
     * @return a new context instance initialized from the input
     */
    CONTEXT createContext(INPUT input);

    /**
     * Configures and returns the workflow definition with its steps.
     *
     * @return the configured {@link Workflow} instance containing the ordered steps
     */
    Workflow<INPUT, CONTEXT, OUTPUT> configure();

    /**
     * Converts the final context into the workflow output after all steps have executed.
     *
     * @param context the context after all steps have been executed
     * @return the workflow output
     */
    OUTPUT buildOutput(CONTEXT context);
}
