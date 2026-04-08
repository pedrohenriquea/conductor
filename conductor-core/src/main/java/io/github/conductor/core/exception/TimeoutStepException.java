package io.github.conductor.core.exception;

import java.time.Duration;

/**
 * Thrown when a {@link io.github.conductor.core.step.composite.TimeoutStep}
 * exceeds its configured timeout duration.
 *
 * <p>Contains the configured timeout duration for diagnostic purposes.</p>
 */
public class TimeoutStepException extends RuntimeException {

    private final Duration timeout;

    /**
     * Creates a new exception indicating that a step exceeded its timeout.
     *
     * @param timeout the configured timeout duration that was exceeded
     */
    public TimeoutStepException(Duration timeout) {
        super("Step exceeded timeout of " + timeout.toMillis() + "ms");
        this.timeout = timeout;
    }

    /**
     * Creates a new exception with a cause.
     *
     * @param timeout the configured timeout duration that was exceeded
     * @param cause   the underlying cause
     */
    public TimeoutStepException(Duration timeout, Throwable cause) {
        super("Step exceeded timeout of " + timeout.toMillis() + "ms", cause);
        this.timeout = timeout;
    }

    /**
     * Returns the configured timeout duration that was exceeded.
     *
     * @return the timeout duration
     */
    public Duration getTimeout() {
        return timeout;
    }
}
