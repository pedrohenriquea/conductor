package io.github.conductor.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorkflowTest {

    @Test
    void shouldExecuteStepsSequentially() {
        List<String> executionOrder = new ArrayList<>();

        IStepWorkflow<Map<String, Object>, String> step1 = ctx -> {
            executionOrder.add("step1");
            ctx.put("value", 1);
        };

        IStepWorkflow<Map<String, Object>, String> step2 = ctx -> {
            executionOrder.add("step2");
            ctx.put("value", (int) ctx.get("value") + 10);
        };

        IWorkflow<String, Map<String, Object>, String> definition = new IWorkflow<>() {
            @Override
            public Map<String, Object> createContext(String input) {
                Map<String, Object> ctx = new HashMap<>();
                ctx.put("input", input);
                return ctx;
            }

            @Override
            public Workflow<String, Map<String, Object>, String> configure() {
                return Workflow.<String, Map<String, Object>, String>builder(this)
                        .addStep(step1)
                        .addStep(step2)
                        .build();
            }

            @Override
            public String buildOutput(Map<String, Object> context) {
                return "result=" + context.get("value");
            }
        };

        Workflow<String, Map<String, Object>, String> workflow = definition.configure();
        String output = workflow.run("test-input");

        assertEquals("result=11", output);
        assertEquals(List.of("step1", "step2"), executionOrder);
    }

    @Test
    void shouldPassInputToContext() {
        IWorkflow<Integer, List<Integer>, Integer> definition = new IWorkflow<>() {
            @Override
            public List<Integer> createContext(Integer input) {
                List<Integer> ctx = new ArrayList<>();
                ctx.add(input);
                return ctx;
            }

            @Override
            public Workflow<Integer, List<Integer>, Integer> configure() {
                return Workflow.<Integer, List<Integer>, Integer>builder(this)
                        .addStep(ctx -> ctx.add(ctx.get(0) * 2))
                        .build();
            }

            @Override
            public Integer buildOutput(List<Integer> context) {
                return context.get(context.size() - 1);
            }
        };

        Workflow<Integer, List<Integer>, Integer> workflow = definition.configure();
        assertEquals(10, workflow.run(5));
    }

    @Test
    void shouldRejectEmptyWorkflow() {
        IWorkflow<String, String, String> definition = new IWorkflow<>() {
            @Override
            public String createContext(String input) { return input; }

            @Override
            public Workflow<String, String, String> configure() {
                return Workflow.<String, String, String>builder(this).build();
            }

            @Override
            public String buildOutput(String context) { return context; }
        };

        assertThrows(IllegalStateException.class, definition::configure);
    }

    @Test
    void shouldRejectNullStep() {
        IWorkflow<String, String, String> definition = new IWorkflow<>() {
            @Override
            public String createContext(String input) { return input; }

            @Override
            public Workflow<String, String, String> configure() {
                return Workflow.<String, String, String>builder(this)
                        .addStep(null)
                        .build();
            }

            @Override
            public String buildOutput(String context) { return context; }
        };

        assertThrows(NullPointerException.class, definition::configure);
    }

    @Test
    void shouldReturnUnmodifiableStepList() {
        IStepWorkflow<String, String> step = ctx -> {};

        IWorkflow<String, String, String> definition = new IWorkflow<>() {
            @Override
            public String createContext(String input) { return input; }

            @Override
            public Workflow<String, String, String> configure() {
                return Workflow.<String, String, String>builder(this)
                        .addStep(step)
                        .build();
            }

            @Override
            public String buildOutput(String context) { return context; }
        };

        Workflow<String, String, String> workflow = definition.configure();
        assertThrows(UnsupportedOperationException.class, () -> workflow.getSteps().add(ctx -> {}));
        assertEquals(1, workflow.getSteps().size());
    }
}
