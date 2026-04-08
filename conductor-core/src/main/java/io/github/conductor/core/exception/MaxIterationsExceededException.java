package io.github.conductor.core.exception;

/**
 * Thrown when a {@link io.github.conductor.core.step.composite.LoopStep}
 * exceeds its configured maximum number of iterations.
 *
 * <p>This is a safety mechanism to prevent infinite loops in workflow execution.</p>
 */
public class MaxIterationsExceededException extends RuntimeException {

    private final int maxIterations;

    /**
     * Creates a new exception indicating that the maximum iteration count was exceeded.
     *
     * @param maxIterations the maximum number of iterations that was configured
     */
    public MaxIterationsExceededException(int maxIterations) {
        super("Loop step exceeded maximum iterations: " + maxIterations);
        this.maxIterations = maxIterations;
    }

    /**
     * Returns the maximum iteration count that was exceeded.
     *
     * @return the configured maximum iterations
     */
    public int getMaxIterations() {
        return maxIterations;
    }
}
