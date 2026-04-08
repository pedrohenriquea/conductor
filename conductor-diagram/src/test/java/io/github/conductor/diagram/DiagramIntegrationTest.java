package io.github.conductor.diagram;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.annotation.StepLabel;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.JoinStrategy;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.ParallelStep;
import io.github.conductor.core.step.composite.RetryPolicy;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests that exercise all 7 composite step types in a single workflow
 * and verify Mermaid and PlantUML output.
 */
class DiagramIntegrationTest {

    // --- Step classes ---
    static class ValidarPedido implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class ReservarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class NotificarFalta implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class ProcessarPagamento implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class NotificarCliente implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class EmitirNotaFiscal implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class IntegrarLogistica implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class DebitarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class EstornarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class AtualizarRastreio implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    static class FinalizarPedido implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }

    private Workflow<String, String, String> buildCompleteWorkflow() {
        IWorkflow<String, String, String> def = new IWorkflow<String, String, String>() {
            @Override public String createContext(String input) { return input; }
            @Override public Workflow<String, String, String> configure() { return null; }
            @Override public String buildOutput(String ctx) { return ctx; }
        };

        // 1. Sequential
        IStepWorkflow<String, String> validar = new ValidarPedido();

        // 2. Conditional
        ConditionalStep<String, String> estoque = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque(), new NotificarFalta());

        // 3. Parallel
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(new ProcessarPagamento(), new NotificarCliente()), JoinStrategy.ALL);

        // 4. Retry
        RetryStep<String, String> retry = new RetryStep<>(
                new EmitirNotaFiscal(), RetryPolicy.exponential(3, Duration.ofMillis(200)));

        // 5. Timeout
        TimeoutStep<String, String> timeout = new TimeoutStep<>(
                new IntegrarLogistica(), Duration.ofSeconds(5));

        // 6. Saga
        SagaStep<String, String> saga = new SagaStep<>(
                new DebitarEstoque(), new EstornarEstoque());

        // 7. Loop
        LoopStep<String, String> loop = new LoopStep<>(
                ctx -> false, new AtualizarRastreio(), 10);

        // 8. Sequential
        IStepWorkflow<String, String> finalizar = new FinalizarPedido();

        return Workflow.<String, String, String>builder(def)
                .addStep(validar)
                .addStep(estoque)
                .addStep(parallel)
                .addStep(retry)
                .addStep(timeout)
                .addStep(saga)
                .addStep(loop)
                .addStep(finalizar)
                .build();
    }

    @Test
    void shouldGenerateMermaidWithAllStepTypes() {
        Workflow<String, String, String> wf = buildCompleteWorkflow();
        String mermaid = DiagramGenerator.toMermaid(wf);

        assertTrue(mermaid.contains("flowchart TD"));
        assertTrue(mermaid.contains("Inicio"));
        assertTrue(mermaid.contains("Fim"));
        assertTrue(mermaid.contains("ValidarPedido"));
        assertTrue(mermaid.contains("ReservarEstoque"));
        assertTrue(mermaid.contains("NotificarFalta"));
        assertTrue(mermaid.contains("ProcessarPagamento"));
        assertTrue(mermaid.contains("NotificarCliente"));
        assertTrue(mermaid.contains("EmitirNotaFiscal"));
        assertTrue(mermaid.contains("retry 3x"));
        assertTrue(mermaid.contains("IntegrarLogistica"));
        assertTrue(mermaid.contains("timeout 5s"));
        assertTrue(mermaid.contains("DebitarEstoque"));
        assertTrue(mermaid.contains("EstornarEstoque"));
        assertTrue(mermaid.contains("compensation"));
        assertTrue(mermaid.contains("AtualizarRastreio"));
        assertTrue(mermaid.contains("FinalizarPedido"));
        // Conditional edges
        assertTrue(mermaid.contains("Sim"));
        assertTrue(mermaid.contains("Nao"));
    }

    @Test
    void shouldGeneratePlantUMLWithAllStepTypes() {
        Workflow<String, String, String> wf = buildCompleteWorkflow();
        String plantuml = DiagramGenerator.toPlantUML(wf);

        assertTrue(plantuml.contains("@startuml"));
        assertTrue(plantuml.contains("@enduml"));
        assertTrue(plantuml.contains("start"));
        assertTrue(plantuml.contains("stop"));
        assertTrue(plantuml.contains(":ValidarPedido;"));
        assertTrue(plantuml.contains("if ("));
        assertTrue(plantuml.contains("endif"));
        assertTrue(plantuml.contains(":ReservarEstoque;"));
        assertTrue(plantuml.contains(":NotificarFalta;"));
        assertTrue(plantuml.contains("fork"));
        assertTrue(plantuml.contains("fork again"));
        assertTrue(plantuml.contains("end fork"));
        assertTrue(plantuml.contains(":ProcessarPagamento;"));
        assertTrue(plantuml.contains(":NotificarCliente;"));
        assertTrue(plantuml.contains("retry 3x"));
        assertTrue(plantuml.contains("timeout 5s"));
        assertTrue(plantuml.contains("saga: compensate with EstornarEstoque"));
        assertTrue(plantuml.contains("while ("));
        assertTrue(plantuml.contains("endwhile"));
        assertTrue(plantuml.contains(":AtualizarRastreio;"));
        assertTrue(plantuml.contains(":FinalizarPedido;"));
    }

    // --- Deep composition: RetryStep wrapping TimeoutStep wrapping ConditionalStep ---

    @Test
    void shouldRenderDeepCompositionInMermaid() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque(), new NotificarFalta());
        TimeoutStep<String, String> timeout = new TimeoutStep<>(cond, Duration.ofSeconds(3));
        RetryStep<String, String> retry = new RetryStep<>(timeout, RetryPolicy.fixed(2, Duration.ofMillis(100)));

        Workflow<String, String, String> wf = buildWorkflow(retry);
        String mermaid = DiagramGenerator.toMermaid(wf);

        assertTrue(mermaid.contains("flowchart TD"));
        // The conditional node should have both retry and timeout annotations
        // The condition node gets annotated with timeout 3s, then retry 2x
        assertTrue(mermaid.contains("timeout 3s"));
        assertTrue(mermaid.contains("retry 2x"));
        assertTrue(mermaid.contains("ReservarEstoque"));
        assertTrue(mermaid.contains("NotificarFalta"));
    }

    @Test
    void shouldRenderDeepCompositionInPlantUML() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque(), new NotificarFalta());
        TimeoutStep<String, String> timeout = new TimeoutStep<>(cond, Duration.ofSeconds(3));
        RetryStep<String, String> retry = new RetryStep<>(timeout, RetryPolicy.fixed(2, Duration.ofMillis(100)));

        Workflow<String, String, String> wf = buildWorkflow(retry);
        String plantuml = DiagramGenerator.toPlantUML(wf);

        assertTrue(plantuml.contains("@startuml"));
        assertTrue(plantuml.contains("if ("));
        assertTrue(plantuml.contains("endif"));
        assertTrue(plantuml.contains("note right"));
        assertTrue(plantuml.contains("timeout 3s"));
        assertTrue(plantuml.contains("retry 2x"));
    }

    @SafeVarargs
    private final Workflow<String, String, String> buildWorkflow(IStepWorkflow<String, String>... steps) {
        IWorkflow<String, String, String> def = new IWorkflow<String, String, String>() {
            @Override public String createContext(String input) { return input; }
            @Override public Workflow<String, String, String> configure() { return null; }
            @Override public String buildOutput(String ctx) { return ctx; }
        };
        Workflow.Builder<String, String, String> builder = Workflow.builder(def);
        for (IStepWorkflow<String, String> step : steps) {
            builder.addStep(step);
        }
        return builder.build();
    }

    // --- Regression: workflow without any labels/descriptions produces same output ---

    @Test
    void shouldProduceIdenticalOutputForWorkflowWithoutLabels() {
        Workflow<String, String, String> wf = buildCompleteWorkflow();

        // PlantUML should still contain all step class names
        String plantuml = DiagramGenerator.toPlantUML(wf);
        assertTrue(plantuml.contains(":ValidarPedido;"));
        assertTrue(plantuml.contains(":FinalizarPedido;"));
        assertTrue(plantuml.contains("if ("));
        assertTrue(plantuml.contains("while ("));
        assertTrue(plantuml.contains("fork"));

        // Mermaid should still contain all step names
        String mermaid = DiagramGenerator.toMermaid(wf);
        assertTrue(mermaid.contains("ValidarPedido"));
        assertTrue(mermaid.contains("FinalizarPedido"));
    }

    // --- Integration: workflow with descriptive labels ---

    @StepLabel("Validar Pedido")
    static class LabeledValidarPedido implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Reservar Estoque")
    static class LabeledReservarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Notificar Falta")
    static class LabeledNotificarFalta implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Emitir Nota Fiscal")
    static class LabeledEmitirNotaFiscal implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Integrar Logistica")
    static class LabeledIntegrarLogistica implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Debitar Estoque")
    static class LabeledDebitarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Estornar Estoque")
    static class LabeledEstornarEstoque implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Atualizar Rastreio")
    static class LabeledAtualizarRastreio implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }
    @StepLabel("Finalizar Pedido")
    static class LabeledFinalizarPedido implements IStepWorkflow<String, String> {
        @Override public void execute(String ctx) {}
    }

    private Workflow<String, String, String> buildLabeledWorkflow() {
        IWorkflow<String, String, String> def = new IWorkflow<String, String, String>() {
            @Override public String createContext(String input) { return input; }
            @Override public Workflow<String, String, String> configure() { return null; }
            @Override public String buildOutput(String ctx) { return ctx; }
        };

        ConditionalStep<String, String> estoque = new ConditionalStep<>(
                ctx -> true, new LabeledReservarEstoque(), new LabeledNotificarFalta(),
                "Estoque disponivel");

        RetryStep<String, String> retry = new RetryStep<>(
                new LabeledEmitirNotaFiscal(), RetryPolicy.exponential(3, Duration.ofMillis(200)));

        TimeoutStep<String, String> timeout = new TimeoutStep<>(
                new LabeledIntegrarLogistica(), Duration.ofSeconds(5));

        SagaStep<String, String> saga = new SagaStep<>(
                new LabeledDebitarEstoque(), new LabeledEstornarEstoque());

        LoopStep<String, String> loop = new LoopStep<>(
                ctx -> false, new LabeledAtualizarRastreio(), 10, "Rastreio pendente");

        return Workflow.<String, String, String>builder(def)
                .addStep(new LabeledValidarPedido())
                .addStep(estoque)
                .addStep(retry)
                .addStep(timeout)
                .addStep(saga)
                .addStep(loop)
                .addStep(new LabeledFinalizarPedido())
                .build();
    }

    @Test
    void shouldGeneratePlantUMLWithDescriptiveLabels() {
        Workflow<String, String, String> wf = buildLabeledWorkflow();
        String plantuml = DiagramGenerator.toPlantUML(wf);

        // Labeled steps should show their labels
        assertTrue(plantuml.contains(":Validar Pedido;"), "Should contain labeled step name");
        assertTrue(plantuml.contains(":Finalizar Pedido;"), "Should contain labeled step name");

        // ConditionalStep with description should use description instead of [Conditional] prefix
        assertTrue(plantuml.contains("if (Estoque disponivel?"), "Should use conditional description");
        assertFalse(plantuml.contains("[Conditional]"), "Should not contain [Conditional] prefix");

        // Branches should use their @StepLabel
        assertTrue(plantuml.contains(":Reservar Estoque;"), "Should contain labeled true branch");
        assertTrue(plantuml.contains(":Notificar Falta;"), "Should contain labeled false branch");

        // RetryStep without description should resolve to delegate's @StepLabel
        assertTrue(plantuml.contains(":Emitir Nota Fiscal;"), "Should resolve retry delegate label");

        // TimeoutStep without description should resolve to delegate's @StepLabel
        assertTrue(plantuml.contains(":Integrar Logistica;"), "Should resolve timeout delegate label");

        // SagaStep without description should resolve to action's @StepLabel
        assertTrue(plantuml.contains(":Debitar Estoque;"), "Should resolve saga action label");
        assertTrue(plantuml.contains("compensate with Estornar Estoque"),
                "Should resolve saga compensation label");

        // LoopStep with description
        assertTrue(plantuml.contains("while (Rastreio pendente?"), "Should use loop description");
        assertFalse(plantuml.contains("[Loop]"), "Should not contain [Loop] prefix");

        // Loop body should use @StepLabel
        assertTrue(plantuml.contains(":Atualizar Rastreio;"), "Should contain labeled loop body");
    }

    @Test
    void shouldGenerateMermaidWithDescriptiveLabels() {
        Workflow<String, String, String> wf = buildLabeledWorkflow();
        String mermaid = DiagramGenerator.toMermaid(wf);

        // Labeled steps
        assertTrue(mermaid.contains("Validar Pedido"), "Should contain labeled step");
        assertTrue(mermaid.contains("Finalizar Pedido"), "Should contain labeled step");

        // Conditional with description
        assertTrue(mermaid.contains("Estoque disponivel"), "Should use conditional description");

        // Loop with description
        assertTrue(mermaid.contains("Rastreio pendente"), "Should use loop description");

        // Delegate labels via @StepLabel
        assertTrue(mermaid.contains("Emitir Nota Fiscal"), "Should resolve retry delegate label");
        assertTrue(mermaid.contains("Integrar Logistica"), "Should resolve timeout delegate label");
        assertTrue(mermaid.contains("Debitar Estoque"), "Should resolve saga action label");
    }
}
