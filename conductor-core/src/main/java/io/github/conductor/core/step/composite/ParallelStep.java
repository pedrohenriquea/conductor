package io.github.conductor.core.step.composite;

import io.github.conductor.core.IDescribableStep;
import io.github.conductor.core.IStepWorkflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

/**
 * A composite step that executes multiple steps in parallel.
 *
 * <p>Each branch runs on a separate thread using the configured {@link Executor}.
 * The join behavior is determined by the {@link JoinStrategy}:</p>
 * <ul>
 *   <li>{@code ALL} — waits for every branch to complete</li>
 *   <li>{@code ANY} — proceeds as soon as the first branch completes</li>
 * </ul>
 *
 * <p><strong>Thread safety:</strong> All branches share the same context reference.
 * The caller is responsible for ensuring the context is thread-safe (e.g., using
 * a {@code ConcurrentHashMap}) when branches modify it concurrently.</p>
 *
 * <p>Since this class implements {@link IStepWorkflow}, it is fully composable
 * and can be used anywhere a regular step is expected.</p>
 *
 * @param <CONTEXT> the type of the shared mutable context passed between steps
 * @param <OUTPUT>  the type of the final workflow output
 */
public final class ParallelStep<CONTEXT, OUTPUT> implements IStepWorkflow<CONTEXT, OUTPUT>, IDescribableStep {

    private final List<IStepWorkflow<CONTEXT, OUTPUT>> steps;
    private final JoinStrategy joinStrategy;
    private final Executor executor;
    private final String description;

    /**
     * Creates a parallel step with a specific join strategy, executor, and description.
     *
     * @param steps        the steps to execute in parallel (must not be empty)
     * @param joinStrategy the strategy for joining branches
     * @param executor     the executor to run branches on
     * @param description  an optional human-readable description for diagram labels; may be {@code null}
     */
    public ParallelStep(List<IStepWorkflow<CONTEXT, OUTPUT>> steps,
                        JoinStrategy joinStrategy,
                        Executor executor,
                        String description) {
        Objects.requireNonNull(steps, "steps must not be null");
        Objects.requireNonNull(joinStrategy, "joinStrategy must not be null");
        Objects.requireNonNull(executor, "executor must not be null");
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("steps must not be empty");
        }
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
        this.joinStrategy = joinStrategy;
        this.executor = executor;
        this.description = description;
    }

    /**
     * Creates a parallel step with a specific join strategy and executor.
     *
     * @param steps        the steps to execute in parallel (must not be empty)
     * @param joinStrategy the strategy for joining branches
     * @param executor     the executor to run branches on
     */
    public ParallelStep(List<IStepWorkflow<CONTEXT, OUTPUT>> steps,
                        JoinStrategy joinStrategy,
                        Executor executor) {
        this(steps, joinStrategy, executor, null);
    }

    /**
     * Creates a parallel step with the default executor ({@code ForkJoinPool.commonPool()}).
     *
     * @param steps        the steps to execute in parallel
     * @param joinStrategy the strategy for joining branches
     */
    public ParallelStep(List<IStepWorkflow<CONTEXT, OUTPUT>> steps, JoinStrategy joinStrategy) {
        this(steps, joinStrategy, ForkJoinPool.commonPool(), null);
    }

    /**
     * Creates a parallel step with {@link JoinStrategy#ALL} and the default executor.
     *
     * @param steps the steps to execute in parallel
     */
    public ParallelStep(List<IStepWorkflow<CONTEXT, OUTPUT>> steps) {
        this(steps, JoinStrategy.ALL, ForkJoinPool.commonPool(), null);
    }

    @Override
    public void execute(CONTEXT context) {
        List<CompletableFuture<Void>> futures = new ArrayList<>(steps.size());
        for (IStepWorkflow<CONTEXT, OUTPUT> step : steps) {
            futures.add(CompletableFuture.runAsync(() -> step.execute(context), executor));
        }

        if (joinStrategy == JoinStrategy.ALL) {
            executeAll(futures);
        } else {
            executeAny(futures);
        }
    }

    private void executeAll(List<CompletableFuture<Void>> futures) {
        CompletableFuture<Void> all = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );
        try {
            all.get();
        } catch (ExecutionException e) {
            throw unwrap(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Parallel execution interrupted", e);
        }
    }

    private void executeAny(List<CompletableFuture<Void>> futures) {
        CompletableFuture<Object> any = CompletableFuture.anyOf(
                futures.toArray(new CompletableFuture[0])
        );
        try {
            any.get();
        } catch (ExecutionException e) {
            throw unwrap(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Parallel execution interrupted", e);
        }
    }

    private RuntimeException unwrap(ExecutionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof RuntimeException) {
            return (RuntimeException) cause;
        }
        return new RuntimeException(cause);
    }

    /**
     * Returns the list of steps executed in parallel.
     *
     * @return an unmodifiable list of steps
     */
    public List<IStepWorkflow<CONTEXT, OUTPUT>> getSteps() {
        return steps;
    }

    /**
     * Returns the join strategy.
     *
     * @return the join strategy
     */
    public JoinStrategy getJoinStrategy() {
        return joinStrategy;
    }

    /**
     * Returns the executor used for parallel execution.
     *
     * @return the executor
     */
    public Executor getExecutor() {
        return executor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription() {
        return description;
    }
}
