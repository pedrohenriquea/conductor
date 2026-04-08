package io.github.conductor.core;

/**
 * A step that can provide an optional human-readable description for use
 * as a display label in generated diagrams.
 *
 * <p>When a step implements this interface and {@link #getDescription()} returns
 * a non-null value, diagram renderers will use that description as the step's
 * label instead of deriving it from the class name or annotations.</p>
 *
 * <p>This interface is implemented by all composite steps
 * ({@code ConditionalStep}, {@code LoopStep}, {@code ParallelStep},
 * {@code RetryStep}, {@code TimeoutStep}, {@code SagaStep}) to support
 * inline description of steps created programmatically.</p>
 *
 * @see io.github.conductor.core.annotation.StepLabel
 */
public interface IDescribableStep {

    /**
     * Returns an optional human-readable description for this step,
     * used as a display label in diagrams.
     *
     * @return the description, or {@code null} if not set
     */
    String getDescription();
}
