package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;

import java.util.Objects;

/**
 * A composite step that wraps a delegate step with retry logic.
 *
 * <p>When the delegate step throws an exception, this step will retry execution
 * according to the configured {@link RetryPolicy}. The delay between retries
 * follows the policy's backoff strategy (fixed or exponential).</p>
 *
 * <p>If all retry attempts are exhausted, the last exception is rethrown as-is
 * (not wrapped in another exception).</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class RetryStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    private final IStepWorkflow<CONTEXT, OUTPUT> delegate;
    private final RetryPolicy policy;
    private final String description;

    /**
     * Creates a retry step wrapping the given delegate with the specified policy and description.
     *
     * @param delegate    the step to execute with retry
     * @param policy      the retry policy defining attempts, delay, and filters
     * @param description an optional human-readable description for diagram labels; may be {@code null}
     */
    public RetryStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, RetryPolicy policy, String description) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.policy = Objects.requireNonNull(policy, "policy must not be null");
        this.description = description;
    }

    /**
     * Creates a retry step wrapping the given delegate with the specified policy.
     *
     * @param delegate the step to execute with retry
     * @param policy   the retry policy defining attempts, delay, and filters
     */
    public RetryStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, RetryPolicy policy) {
        this(delegate, policy, null);
    }

    @Override
    public void execute(CONTEXT context) {
        Exception lastException = null;
        for (int attempt = 0; attempt < policy.getMaxAttempts(); attempt++) {
            try {
                delegate.execute(context);
                return;
            } catch (Exception e) {
                lastException = e;
                if (!policy.shouldRetry(e)) {
                    throw rethrow(e);
                }
                if (attempt < policy.getMaxAttempts() - 1) {
                    sleep(policy.delayForAttempt(attempt));
                }
            }
        }
        throw rethrow(lastException);
    }

    private void sleep(java.time.Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Retry interrupted", e);
        }
    }

    private RuntimeException rethrow(Exception e) {
        if (e instanceof RuntimeException) {
            return (RuntimeException) e;
        }
        return new RuntimeException(e);
    }

    /**
     * Returns the delegate step being retried.
     *
     * @return the delegate step
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getDelegate() {
        return delegate;
    }

    /**
     * Returns the retry policy.
     *
     * @return the policy
     */
    public RetryPolicy getRetryPolicy() {
        return policy;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }
}
