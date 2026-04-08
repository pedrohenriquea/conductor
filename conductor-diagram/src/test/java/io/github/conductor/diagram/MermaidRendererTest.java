package io.github.conductor.diagram;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.JoinStrategy;
import io.github.conductor.core.step.composite.ParallelStep;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MermaidRendererTest {

    private MermaidRenderer renderer;
    private WorkflowAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        renderer = new MermaidRenderer();
        analyzer = new WorkflowAnalyzer();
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
    void shouldContainFlowchartTD() {
        Workflow<String, String, String> wf = buildWorkflow(new ValidarPedido());
        DiagramModel model = analyzer.analyze(wf);
        String output = renderer.render(model);
        assertTrue(output.startsWith("flowchart TD\n"));
    }

    @Test
    void shouldRenderSequentialWorkflow() {
        Workflow<String, String, String> wf = buildWorkflow(new ValidarPedido(), new ProcessarPagamento());
        DiagramModel model = analyzer.analyze(wf);
        String output = renderer.render(model);

        assertTrue(output.contains("([Inicio])"));
        assertTrue(output.contains("[ValidarPedido]"));
        assertTrue(output.contains("[ProcessarPagamento]"));
        assertTrue(output.contains("([Fim])"));
        assertTrue(output.contains("-->"));
    }

    @Test
    void shouldRenderConditionalStepAsDiamond() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new ReservarEstoque(), new NotificarFalta());
        Workflow<String, String, String> wf = buildWorkflow(cond);
        DiagramModel model = analyzer.analyze(wf);
        String output = renderer.render(model);

        // Condition node should be rendered as diamond
        assertTrue(output.contains("{[Conditional] ConditionalStep}"));
        // Branches with labels
        assertTrue(output.contains("-->|Sim|"));
        assertTrue(output.contains("-->|Nao|"));
    }

    @Test
    void shouldRenderParallelStepAsForkJoin() {
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(new ValidarPedido(), new ProcessarPagamento()), JoinStrategy.ALL);
        Workflow<String, String, String> wf = buildWorkflow(parallel);
        DiagramModel model = analyzer.analyze(wf);
        String output = renderer.render(model);

        // Fork and join nodes should use subroutine shape
        assertTrue(output.contains("[["));
        assertTrue(output.contains("]]"));
        // Both branches should connect from fork
        assertTrue(output.contains("[ValidarPedido]"));
        assertTrue(output.contains("[ProcessarPagamento]"));
    }

    @Test
    void shouldRenderParseableOutput() {
        Workflow<String, String, String> wf = buildWorkflow(new ValidarPedido());
        DiagramModel model = analyzer.analyze(wf);
        String output = renderer.render(model);

        assertTrue(output.contains("flowchart TD"));
        // Every line should be non-empty (except possibly trailing newline)
        String[] lines = output.split("\n");
        for (String line : lines) {
            assertFalse(line.trim().isEmpty(), "Found empty line in output");
        }
    }

    @Test
    void shouldThrowOnNullModel() {
        assertThrows(NullPointerException.class, () -> renderer.render(null));
    }
}
