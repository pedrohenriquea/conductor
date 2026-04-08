package io.github.conductor.core.step.composite;

/**
 * Strategy for joining parallel branches in a {@link ParallelStep}.
 */
public enum JoinStrategy {

    /**
     * Wait for all branches to complete before proceeding.
     * If any branch fails, the exception is propagated after all branches finish.
     */
    ALL,

    /**
     * Wait for the first branch to complete, then proceed immediately.
     * Remaining branches are cancelled.
     */
    ANY
}
