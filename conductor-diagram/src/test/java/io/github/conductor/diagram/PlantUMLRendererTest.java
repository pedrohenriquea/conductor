package io.github.conductor.diagram;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.JoinStrategy;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.ParallelStep;
import io.github.conductor.core.step.composite.RetryPolicy;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlantUMLRendererTest {

    private PlantUMLRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new PlantUMLRenderer();
    }

    static class ValidarPedido implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class ReservarEstoque implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class NotificarFalta implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class ProcessarPagamento implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class CompensateStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    @SafeVarargs
    private final Workflow<String, String, String> buildWorkflow(IStepWorkflow<String, String>... steps) {
        IWorkflow<String, String, String> def = new IWorkflow<String, String, String>() {
            @Override
            public String createContext(String input) { return input; }
            @Override
            public Workflow<String, String, String> configure() { return null; }
            @Override
            public String buildOutput(String context) { return context; }
        };
        Workflow.Builder<String, String, String> builder = Workflow.builder(def);
        for (IStepWorkflow<String, String> step : steps) {
            builder.addStep(step);
        }
        return builder.build();
    }

    @Test
    void shouldContainStartUmlAndEndUml() {
        Workflow<String, String, String> wf = buildWorkflow(new ValidarPedido());
        String output = renderer.render(wf);
        assertTrue(output.contains("@startuml"));
        assertTrue(output.contains("@enduml"));
        assertTrue(output.contains("start"));
        assertTrue(output.contains("stop"));
    }

    @Test
    void shouldRenderSequentialSteps() {
        Workflow<String, String, String> wf = buildWorkflow(new ValidarPedido(), new ProcessarPagamento());
        String output = renderer.render(wf);
        assertTrue(output.contains(":ValidarPedido;"));
        assertTrue(output.contains(":ProcessarPagamento;"));
    }

    @Test
    void shouldRenderConditionalStepAsIfThenElse() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque(), new NotificarFalta());
        Workflow<String, String, String> wf = buildWorkflow(cond);
        String output = renderer.render(wf);
        assertTrue(output.contains("if ("));
        assertTrue(output.contains(") then (sim)"));
        assertTrue(output.contains("else (nao)"));
        assertTrue(output.contains("endif"));
        assertTrue(output.contains(":ReservarEstoque;"));
        assertTrue(output.contains(":NotificarFalta;"));
    }

    @Test
    void shouldRenderConditionalStepWithoutElse() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque());
        Workflow<String, String, String> wf = buildWorkflow(cond);
        String output = renderer.render(wf);
        assertTrue(output.contains("if ("));
        assertTrue(output.contains("endif"));
        assertFalse(output.contains("else (nao)"));
    }

    @Test
    void shouldRenderLoopStepAsWhile() {
        LoopStep<String, String> loop = new LoopStep<>(ctx -> false, new ValidarPedido(), 10);
        Workflow<String, String, String> wf = buildWorkflow(loop);
        String output = renderer.render(wf);
        assertTrue(output.contains("while ("));
        assertTrue(output.contains("endwhile"));
        assertTrue(output.contains(":ValidarPedido;"));
    }

    @Test
    void shouldRenderParallelStepAsFork() {
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(new ValidarPedido(), new ProcessarPagamento()), JoinStrategy.ALL);
        Workflow<String, String, String> wf = buildWorkflow(parallel);
        String output = renderer.render(wf);
        assertTrue(output.contains("fork"));
        assertTrue(output.contains("fork again"));
        assertTrue(output.contains("end fork"));
        assertTrue(output.contains(":ValidarPedido;"));
        assertTrue(output.contains(":ProcessarPagamento;"));
    }

    @Test
    void shouldRenderRetryStepWithNoteRight() {
        RetryStep<String, String> retry = new RetryStep<>(
                new ValidarPedido(), RetryPolicy.fixed(3, Duration.ofMillis(100)));
        Workflow<String, String, String> wf = buildWorkflow(retry);
        String output = renderer.render(wf);
        assertTrue(output.contains(":ValidarPedido;"));
        assertTrue(output.contains("note right"));
        assertTrue(output.contains("retry 3x"));
        assertTrue(output.contains("end note"));
    }

    @Test
    void shouldRenderTimeoutStepWithNoteRight() {
        TimeoutStep<String, String> timeout = new TimeoutStep<>(
                new ValidarPedido(), Duration.ofSeconds(5));
        Workflow<String, String, String> wf = buildWorkflow(timeout);
        String output = renderer.render(wf);
        assertTrue(output.contains(":ValidarPedido;"));
        assertTrue(output.contains("note right"));
        assertTrue(output.contains("timeout 5s"));
        assertTrue(output.contains("end note"));
    }

    @Test
    void shouldRenderSagaStepWithNoteRight() {
        SagaStep<String, String> saga = new SagaStep<>(new ValidarPedido(), new CompensateStep());
        Workflow<String, String, String> wf = buildWorkflow(saga);
        String output = renderer.render(wf);
        assertTrue(output.contains(":ValidarPedido;"));
        assertTrue(output.contains("note right"));
        assertTrue(output.contains("saga: compensate with CompensateStep"));
        assertTrue(output.contains("end note"));
    }

    @Test
    void shouldThrowOnNullWorkflow() {
        assertThrows(NullPointerException.class, () -> renderer.render((Workflow<?, ?, ?>) null));
    }

    @Test
    void shouldThrowOnNullModel() {
        assertThrows(NullPointerException.class, () -> renderer.render((DiagramModel) null));
    }
}
