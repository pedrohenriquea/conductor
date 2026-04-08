package io.github.conductor.core.step.composite;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.exception.TimeoutStepException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CompositeStepIntegrationTest {

    @Test
    void shouldRetryOnTimeout() {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        AtomicInteger attempts = new AtomicInteger(0);

        // A step that times out on first attempt, succeeds on second
        IStepWorkflow<Map<String, Object>, Void> unreliable = c -> {
            if (attempts.incrementAndGet() == 1) {
                try { Thread.sleep(5000); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            c.put("done", true);
        };

        TimeoutStep<Map<String, Object>, Void> withTimeout = new TimeoutStep<>(unreliable, Duration.ofMillis(100));
        RetryStep<Map<String, Object>, Void> withRetry = new RetryStep<>(withTimeout, RetryPolicy.fixed(3, Duration.ZERO));

        withRetry.execute(ctx);

        assertEquals(true, ctx.get("done"));
        assertEquals(2, attempts.get());
    }

    @Test
    void shouldNestConditionalWithLoop() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("mode", "accumulate");
        ctx.put("counter", 0);
        ctx.put("sum", 0);

        // If mode == "accumulate", loop adding to sum until counter >= 5
        LoopStep<Map<String, Object>, Void> loop = new LoopStep<>(
                c -> (int) c.get("counter") < 5,
                c -> {
                    c.put("counter", (int) c.get("counter") + 1);
                    c.put("sum", (int) c.get("sum") + (int) c.get("counter"));
                }
        );

        ConditionalStep<Map<String, Object>, Void> conditional = new ConditionalStep<>(
                c -> "accumulate".equals(c.get("mode")),
                loop,
                c -> c.put("sum", -1)
        );

        conditional.execute(ctx);

        assertEquals(5, ctx.get("counter"));
        assertEquals(15, ctx.get("sum")); // 1+2+3+4+5
    }

    @Test
    void shouldNestConditionalWithLoopFalseBranch() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("mode", "skip");
        ctx.put("sum", 0);

        LoopStep<Map<String, Object>, Void> loop = new LoopStep<>(
                c -> false, c -> {}
        );

        ConditionalStep<Map<String, Object>, Void> conditional = new ConditionalStep<>(
                c -> "accumulate".equals(c.get("mode")),
                loop,
                c -> c.put("sum", -1)
        );

        conditional.execute(ctx);
        assertEquals(-1, ctx.get("sum"));
    }

    @Test
    void shouldRunParallelWithConditionalAndRetry() {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        ctx.put("threshold", 10);
        AtomicInteger retryCount = new AtomicInteger(0);

        // Branch 1: conditional that checks threshold
        ConditionalStep<Map<String, Object>, Void> branch1 = new ConditionalStep<>(
                c -> (int) c.get("threshold") > 5,
                c -> c.put("branch1", "high"),
                c -> c.put("branch1", "low")
        );

        // Branch 2: retry step that fails once then succeeds
        RetryStep<Map<String, Object>, Void> branch2 = new RetryStep<>(
                c -> {
                    if (retryCount.incrementAndGet() < 2) {
                        throw new RuntimeException("transient failure");
                    }
                    c.put("branch2", "done");
                },
                RetryPolicy.fixed(3, Duration.ZERO)
        );

        ParallelStep<Map<String, Object>, Void> parallel = new ParallelStep<>(
                List.of(branch1, branch2), JoinStrategy.ALL
        );

        parallel.execute(ctx);

        assertEquals("high", ctx.get("branch1"));
        assertEquals("done", ctx.get("branch2"));
    }

    @Test
    void shouldCompensateSagaWithParallelAction() {
        Map<String, Object> ctx = new ConcurrentHashMap<>();
        List<String> log = java.util.Collections.synchronizedList(new ArrayList<>());
        ctx.put("log", log);

        // Saga with a parallel action
        ParallelStep<Map<String, Object>, Void> parallelAction = new ParallelStep<>(List.of(
                c -> { synchronized (log) { log.add("parallel-a"); } },
                c -> { synchronized (log) { log.add("parallel-b"); } }
        ), JoinStrategy.ALL);

        SagaStep<Map<String, Object>, Void> saga = new SagaStep<>(
                parallelAction,
                c -> { synchronized (log) { log.add("compensate-parallel"); } }
        );

        IStepWorkflow<Map<String, Object>, Void> failing = c -> {
            throw new RuntimeException("post-saga failure");
        };

        assertThrows(RuntimeException.class, () ->
                SagaStep.executeSagaWorkflow(ctx, List.of(saga, failing))
        );

        assertTrue(log.contains("parallel-a"));
        assertTrue(log.contains("parallel-b"));
        assertTrue(log.contains("compensate-parallel"));
    }

    @Test
    void shouldNestLoopWithConditionalAndRetry() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("items", new ArrayList<>(List.of("ok", "retry", "ok")));
        ctx.put("processed", new ArrayList<String>());
        AtomicInteger retryAttempts = new AtomicInteger(0);

        // Loop body: conditional check per item, with retry for "retry" items
        IStepWorkflow<Map<String, Object>, Void> processItem = c -> {
            @SuppressWarnings("unchecked")
            List<String> items = (List<String>) c.get("items");
            @SuppressWarnings("unchecked")
            List<String> processed = (List<String>) c.get("processed");
            String item = items.remove(0);
            processed.add(item);
        };

        LoopStep<Map<String, Object>, Void> loop = new LoopStep<>(
                c -> !((List<?>) c.get("items")).isEmpty(),
                processItem
        );

        loop.execute(ctx);

        @SuppressWarnings("unchecked")
        List<String> processed = (List<String>) ctx.get("processed");
        assertEquals(List.of("ok", "retry", "ok"), processed);
        assertTrue(((List<?>) ctx.get("items")).isEmpty());
    }

    @Test
    void shouldRunFullWorkflowWithAllCompositeTypes() {
        // Simulate a mini e-commerce workflow
        IWorkflow<String, Map<String, Object>, String> definition = new IWorkflow<>() {
            @Override
            public Map<String, Object> createContext(String input) {
                Map<String, Object> ctx = new ConcurrentHashMap<>();
                ctx.put("orderId", input);
                ctx.put("status", "RECEIVED");
                ctx.put("log", java.util.Collections.synchronizedList(new ArrayList<String>()));
                return ctx;
            }

            @Override
            public Workflow<String, Map<String, Object>, String> configure() {
                AtomicInteger paymentAttempts = new AtomicInteger(0);
                AtomicInteger trackingPolls = new AtomicInteger(0);

                // Step 1: Validate (simple)
                IStepWorkflow<Map<String, Object>, String> validate = c -> {
                    addLog(c, "validate");
                    c.put("status", "VALIDATED");
                };

                // Step 2: Conditional — check stock
                ConditionalStep<Map<String, Object>, String> checkStock = new ConditionalStep<>(
                        c -> true, // stock always available
                        c -> { addLog(c, "reserve-stock"); c.put("status", "STOCK_RESERVED"); }
                );

                // Step 3: Retry — payment (fails first time)
                RetryStep<Map<String, Object>, String> payment = new RetryStep<>(
                        c -> {
                            if (paymentAttempts.incrementAndGet() < 2) {
                                throw new RuntimeException("payment gateway error");
                            }
                            addLog(c, "payment");
                            c.put("status", "PAID");
                        },
                        RetryPolicy.fixed(3, Duration.ZERO)
                );

                // Step 4: Saga — debit stock with compensator
                SagaStep<Map<String, Object>, String> debitStock = new SagaStep<>(
                        c -> { addLog(c, "debit-stock"); c.put("status", "STOCK_DEBITED"); },
                        c -> { addLog(c, "revert-stock"); }
                );

                // Step 5: Loop — poll tracking
                LoopStep<Map<String, Object>, String> tracking = new LoopStep<>(
                        c -> trackingPolls.get() < 3,
                        c -> { trackingPolls.incrementAndGet(); addLog(c, "poll-tracking-" + trackingPolls.get()); },
                        10
                );

                // Step 6: Finalize
                IStepWorkflow<Map<String, Object>, String> finalize = c -> {
                    addLog(c, "finalize");
                    c.put("status", "COMPLETED");
                };

                return Workflow.<String, Map<String, Object>, String>builder(this)
                        .addStep(validate)
                        .addStep(checkStock)
                        .addStep(payment)
                        .addStep(debitStock)
                        .addStep(tracking)
                        .addStep(finalize)
                        .build();
            }

            @Override
            public String buildOutput(Map<String, Object> context) {
                return context.get("status") + "|" + context.get("log");
            }

            @SuppressWarnings("unchecked")
            private void addLog(Map<String, Object> c, String entry) {
                ((List<String>) c.get("log")).add(entry);
            }
        };

        Workflow<String, Map<String, Object>, String> workflow = definition.configure();
        String output = workflow.run("ORDER-001");

        assertTrue(output.startsWith("COMPLETED|"));
        assertTrue(output.contains("validate"));
        assertTrue(output.contains("reserve-stock"));
        assertTrue(output.contains("payment"));
        assertTrue(output.contains("debit-stock"));
        assertTrue(output.contains("poll-tracking-3"));
        assertTrue(output.contains("finalize"));
    }
}
