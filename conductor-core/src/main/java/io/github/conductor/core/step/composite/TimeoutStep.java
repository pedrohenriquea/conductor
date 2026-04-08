package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.exception.TimeoutStepException;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A composite step that wraps a delegate step with a timeout limit.
 *
 * <p>The delegate step is executed asynchronously. If it does not complete
 * within the configured duration, a {@link TimeoutStepException} is thrown.</p>
 *
 * <p>If the delegate step throws an exception, the original exception is
 * propagated (unwrapped from the async execution context).</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class TimeoutStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    private final IStepWorkflow<CONTEXT, OUTPUT> delegate;
    private final Duration timeout;
    private final ExecutorService executor;
    private final String description;

    /**
     * Creates a timeout step with a custom executor and description.
     *
     * <p>The caller is responsible for managing the executor's lifecycle.</p>
     *
     * @param delegate    the step to execute with a timeout
     * @param timeout     the maximum duration allowed (must be positive)
     * @param executor    the executor to run the delegate on
     * @param description an optional human-readable description for diagram labels; may be {@code null}
     */
    public TimeoutStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, Duration timeout,
                       ExecutorService executor, String description) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout must be positive, got: " + timeout);
        }
        this.description = description;
    }

    /**
     * Creates a timeout step with a custom executor.
     *
     * <p>The caller is responsible for managing the executor's lifecycle.</p>
     *
     * @param delegate the step to execute with a timeout
     * @param timeout  the maximum duration allowed (must be positive)
     * @param executor the executor to run the delegate on
     */
    public TimeoutStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, Duration timeout, ExecutorService executor) {
        this(delegate, timeout, executor, null);
    }

    /**
     * Creates a timeout step using an internal single-thread executor per execution,
     * with a description.
     *
     * @param delegate    the step to execute with a timeout
     * @param timeout     the maximum duration allowed (must be positive)
     * @param description an optional human-readable description for diagram labels; may be {@code null}
     */
    public TimeoutStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, Duration timeout, String description) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout must be positive, got: " + timeout);
        }
        this.executor = null;
        this.description = description;
    }

    /**
     * Creates a timeout step using an internal single-thread executor per execution.
     *
     * @param delegate the step to execute with a timeout
     * @param timeout  the maximum duration allowed (must be positive)
     */
    public TimeoutStep(IStepWorkflow<CONTEXT, OUTPUT> delegate, Duration timeout) {
        this(delegate, timeout, (String) null);
    }

    @Override
    public void execute(CONTEXT context) {
        ExecutorService exec = this.executor != null ? this.executor : Executors.newSingleThreadExecutor();
        CompletableFuture<Void> future = CompletableFuture.runAsync(
                () -> delegate.execute(context), exec
        );
        try {
            future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new TimeoutStepException(timeout, e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new RuntimeException(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Step execution interrupted", e);
        } finally {
            if (this.executor == null) {
                exec.shutdownNow();
            }
        }
    }

    /**
     * Returns the delegate step.
     *
     * @return the delegate
     */
    public IStepWorkflow<CONTEXT, OUTPUT> getDelegate() {
        return delegate;
    }

    /**
     * Returns the configured timeout duration.
     *
     * @return the timeout
     */
    public Duration getTimeout() {
        return timeout;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }
}
