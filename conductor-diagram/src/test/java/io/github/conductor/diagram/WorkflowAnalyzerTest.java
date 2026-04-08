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

class WorkflowAnalyzerTest {

    private WorkflowAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new WorkflowAnalyzer();
    }

    // --- Helper classes ---

    static class StepA implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class StepB implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class StepC implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class CompensateStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    private Workflow<String, String, String> buildWorkflow(IStepWorkflow<String, String>... steps) {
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

    // --- Sequential steps ---

    @Test
    void shouldAnalyzeSequentialWorkflow() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA(), new StepB());
        DiagramModel model = analyzer.analyze(wf);

        // Start + StepA + StepB + End = 4 nodes
        assertEquals(4, model.getNodes().size());
        // Start->StepA, StepA->StepB, StepB->End = 3 edges
        assertEquals(3, model.getEdges().size());

        assertEquals(NodeType.START, model.getNodes().get(0).getType());
        assertEquals("StepA", model.getNodes().get(1).getLabel());
        assertEquals("StepB", model.getNodes().get(2).getLabel());
        assertEquals(NodeType.END, model.getNodes().get(3).getType());
    }

    @Test
    void shouldThrowOnNullWorkflow() {
        assertThrows(NullPointerException.class, () -> analyzer.analyze(null));
    }

    // --- ConditionalStep with both branches ---

    @Test
    void shouldAnalyzeConditionalStepWithBothBranches() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new StepA(), new StepB());
        Workflow<String, String, String> wf = buildWorkflow(cond);
        DiagramModel model = analyzer.analyze(wf);

        // Start + Condition + StepA + StepB + MergeJoin + End = 6 nodes
        assertEquals(6, model.getNodes().size());

        // Find condition node
        DiagramNode condNode = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.CONDITION)
                .findFirst().orElseThrow();
        assertNotNull(condNode);

        // Check Sim and Nao edges
        long simEdges = model.getEdges().stream()
                .filter(e -> "Sim".equals(e.getLabel()) && e.getFromId().equals(condNode.getId()))
                .count();
        long naoEdges = model.getEdges().stream()
                .filter(e -> "Nao".equals(e.getLabel()) && e.getFromId().equals(condNode.getId()))
                .count();
        assertEquals(1, simEdges);
        assertEquals(1, naoEdges);
    }

    // --- ConditionalStep without false branch ---

    @Test
    void shouldAnalyzeConditionalStepWithoutFalseBranch() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new StepA());
        Workflow<String, String, String> wf = buildWorkflow(cond);
        DiagramModel model = analyzer.analyze(wf);

        // Start + Condition + StepA + MergeJoin + End = 5 nodes
        assertEquals(5, model.getNodes().size());

        DiagramNode condNode = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.CONDITION)
                .findFirst().orElseThrow();

        // Nao edge goes from condition to merge
        long naoEdges = model.getEdges().stream()
                .filter(e -> "Nao".equals(e.getLabel()) && e.getFromId().equals(condNode.getId()))
                .count();
        assertEquals(1, naoEdges);
    }

    // --- LoopStep ---

    @Test
    void shouldAnalyzeLoopStep() {
        LoopStep<String, String> loop = new LoopStep<>(ctx -> false, new StepA(), 10);
        Workflow<String, String, String> wf = buildWorkflow(loop);
        DiagramModel model = analyzer.analyze(wf);

        // Start + LoopCondition + StepA (body) + End = 4 nodes
        assertEquals(4, model.getNodes().size());

        DiagramNode loopNode = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.CONDITION)
                .findFirst().orElseThrow();
        assertTrue(loopNode.getLabel().contains("[Loop]"));

        // Check loop-back edge
        long loopEdges = model.getEdges().stream()
                .filter(e -> "loop".equals(e.getLabel()))
                .count();
        assertEquals(1, loopEdges);
    }

    // --- ParallelStep ALL ---

    @Test
    void shouldAnalyzeParallelStepAll() {
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(new StepA(), new StepB()), JoinStrategy.ALL);
        Workflow<String, String, String> wf = buildWorkflow(parallel);
        DiagramModel model = analyzer.analyze(wf);

        // Start + Fork + StepA + StepB + Join + End = 6 nodes
        assertEquals(6, model.getNodes().size());

        long forkNodes = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.FORK).count();
        long joinNodes = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.JOIN).count();
        assertEquals(1, forkNodes);
        assertEquals(1, joinNodes);

        // Join node label is "ALL"
        DiagramNode joinNode = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.JOIN)
                .findFirst().orElseThrow();
        assertEquals("ALL", joinNode.getLabel());
    }

    // --- ParallelStep ANY ---

    @Test
    void shouldAnalyzeParallelStepAny() {
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(new StepA(), new StepB()), JoinStrategy.ANY);
        Workflow<String, String, String> wf = buildWorkflow(parallel);
        DiagramModel model = analyzer.analyze(wf);

        DiagramNode joinNode = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.JOIN)
                .findFirst().orElseThrow();
        assertEquals("ANY", joinNode.getLabel());
    }

    // --- RetryStep ---

    @Test
    void shouldAnalyzeRetryStep() {
        RetryStep<String, String> retry = new RetryStep<>(
                new StepA(), RetryPolicy.fixed(3, Duration.ofMillis(100)));
        Workflow<String, String, String> wf = buildWorkflow(retry);
        DiagramModel model = analyzer.analyze(wf);

        // Start + annotated StepA + End = 3 nodes
        assertEquals(3, model.getNodes().size());

        DiagramNode stepNode = model.getNodes().get(1);
        assertTrue(stepNode.getLabel().contains("retry 3x"));
        assertTrue(stepNode.getLabel().contains("StepA"));
    }

    // --- TimeoutStep ---

    @Test
    void shouldAnalyzeTimeoutStep() {
        TimeoutStep<String, String> timeout = new TimeoutStep<>(
                new StepA(), Duration.ofSeconds(5));
        Workflow<String, String, String> wf = buildWorkflow(timeout);
        DiagramModel model = analyzer.analyze(wf);

        assertEquals(3, model.getNodes().size());

        DiagramNode stepNode = model.getNodes().get(1);
        assertTrue(stepNode.getLabel().contains("timeout 5s"));
        assertTrue(stepNode.getLabel().contains("StepA"));
    }

    // --- SagaStep ---

    @Test
    void shouldAnalyzeSagaStep() {
        SagaStep<String, String> saga = new SagaStep<>(new StepA(), new CompensateStep());
        Workflow<String, String, String> wf = buildWorkflow(saga);
        DiagramModel model = analyzer.analyze(wf);

        // Start + StepA + CompensateStep(compensation) + End = 4 nodes
        assertEquals(4, model.getNodes().size());

        // Check compensation edge
        long compEdges = model.getEdges().stream()
                .filter(e -> "compensate".equals(e.getLabel()))
                .count();
        assertEquals(1, compEdges);

        // Compensation node label
        DiagramNode compNode = model.getNodes().stream()
                .filter(n -> n.getLabel().contains("compensation"))
                .findFirst().orElseThrow();
        assertTrue(compNode.getLabel().contains("CompensateStep"));
    }

    // --- Deep composition: ParallelStep containing ConditionalStep ---

    @Test
    void shouldAnalyzeDeepComposition() {
        ConditionalStep<String, String> cond = new ConditionalStep<>(
                ctx -> true, new StepA(), new StepB());
        ParallelStep<String, String> parallel = new ParallelStep<>(
                List.of(cond, new StepC()));
        Workflow<String, String, String> wf = buildWorkflow(parallel);
        DiagramModel model = analyzer.analyze(wf);

        // Should have fork, join, condition, StepA, StepB, merge, StepC, Start, End
        assertTrue(model.getNodes().size() >= 9);

        long forks = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.FORK).count();
        long conditions = model.getNodes().stream()
                .filter(n -> n.getType() == NodeType.CONDITION).count();
        assertEquals(1, forks);
        assertEquals(1, conditions);
    }

    // --- Multiple analyze calls produce independent results ---

    @Test
    void shouldProduceIndependentResultsPerCall() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA());
        DiagramModel model1 = analyzer.analyze(wf);
        DiagramModel model2 = analyzer.analyze(wf);

        assertEquals(model1.getNodes().size(), model2.getNodes().size());
        // IDs should be the same since counters reset per call
        assertEquals(model1.getNodes().get(0).getId(), model2.getNodes().get(0).getId());
    }
}
