package io.github.conductor.core.step.composite;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration for retry behavior used by {@link RetryStep}.
 *
 * <p>A policy defines the maximum number of attempts, the delay strategy
 * (fixed or exponential backoff), and an optional set of exception types
 * that trigger a retry.</p>
 *
 * <p>Create instances via the factory methods {@link #fixed(int, Duration)}
 * and {@link #exponential(int, Duration)}.</p>
 */
public final class RetryPolicy {

    /**
     * Strategy for calculating delay between retry attempts.
     */
    public enum BackoffStrategy {
        /** Constant delay between attempts. */
        FIXED,
        /** Delay doubles with each attempt: {@code baseDelay * 2^attempt}. */
        EXPONENTIAL
    }

    private final int maxAttempts;
    private final Duration baseDelay;
    private final BackoffStrategy strategy;
    private final Set<Class<? extends Exception>> retryOn;

    private RetryPolicy(int maxAttempts, Duration baseDelay, BackoffStrategy strategy,
                        Set<Class<? extends Exception>> retryOn) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1, got: " + maxAttempts);
        }
        Objects.requireNonNull(baseDelay, "baseDelay must not be null");
        if (baseDelay.isNegative()) {
            throw new IllegalArgumentException("baseDelay must not be negative, got: " + baseDelay);
        }
        this.maxAttempts = maxAttempts;
        this.baseDelay = baseDelay;
        this.strategy = Objects.requireNonNull(strategy, "strategy must not be null");
        this.retryOn = Collections.unmodifiableSet(new HashSet<>(retryOn));
    }

    /**
     * Creates a retry policy with a fixed delay between attempts.
     *
     * @param maxAttempts the maximum number of attempts (must be >= 1)
     * @param delay       the constant delay between attempts
     * @return a new fixed-delay retry policy
     */
    public static RetryPolicy fixed(int maxAttempts, Duration delay) {
        return new RetryPolicy(maxAttempts, delay, BackoffStrategy.FIXED, Collections.emptySet());
    }

    /**
     * Creates a retry policy with exponential backoff.
     * The delay for attempt N is: {@code baseDelay * 2^N}.
     *
     * @param maxAttempts the maximum number of attempts (must be >= 1)
     * @param baseDelay   the base delay (first retry delay)
     * @return a new exponential-backoff retry policy
     */
    public static RetryPolicy exponential(int maxAttempts, Duration baseDelay) {
        return new RetryPolicy(maxAttempts, baseDelay, BackoffStrategy.EXPONENTIAL, Collections.emptySet());
    }

    /**
     * Returns a new policy that only retries for the specified exception types.
     * If no types are specified, all exceptions trigger a retry (the default).
     *
     * @param exceptionTypes the exception types that should trigger retry
     * @return a new policy with the retry filter applied
     */
    @SafeVarargs
    public final RetryPolicy retryOn(Class<? extends Exception>... exceptionTypes) {
        Set<Class<? extends Exception>> types = new HashSet<>(Arrays.asList(exceptionTypes));
        return new RetryPolicy(this.maxAttempts, this.baseDelay, this.strategy, types);
    }

    /**
     * Calculates the delay for a given attempt number (0-based).
     *
     * @param attempt the attempt number (0 for first retry)
     * @return the delay duration for this attempt
     */
    public Duration delayForAttempt(int attempt) {
        if (strategy == BackoffStrategy.FIXED) {
            return baseDelay;
        }
        return baseDelay.multipliedBy(1L << attempt);
    }

    /**
     * Checks whether the given exception should trigger a retry.
     *
     * @param exception the exception to check
     * @return {@code true} if the exception matches the retry filter (or if no filter is set)
     */
    public boolean shouldRetry(Exception exception) {
        if (retryOn.isEmpty()) {
            return true;
        }
        return retryOn.stream().anyMatch(type -> type.isInstance(exception));
    }

    /**
     * Returns the maximum number of attempts.
     *
     * @return the max attempts
     */
    public int getMaxAttempts() {
        return maxAttempts;
    }

    /**
     * Returns the base delay.
     *
     * @return the base delay
     */
    public Duration getBaseDelay() {
        return baseDelay;
    }

    /**
     * Returns the backoff strategy.
     *
     * @return the strategy
     */
    public BackoffStrategy getStrategy() {
        return strategy;
    }

    /**
     * Returns the set of exception types that trigger retry, or an empty set if all exceptions trigger retry.
     *
     * @return unmodifiable set of retryable exception types
     */
    public Set<Class<? extends Exception>> getRetryOn() {
        return retryOn;
    }
}
