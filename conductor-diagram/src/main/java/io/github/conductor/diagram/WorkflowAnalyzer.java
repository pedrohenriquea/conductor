package io.github.conductor.diagram;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.core.step.composite.ConditionalStep;
import io.github.conductor.core.step.composite.LoopStep;
import io.github.conductor.core.step.composite.ParallelStep;
import io.github.conductor.core.step.composite.RetryStep;
import io.github.conductor.core.step.composite.SagaStep;
import io.github.conductor.core.step.composite.TimeoutStep;

import java.util.List;
import java.util.Objects;

/**
 * Analyzes a {@link Workflow} and produces a {@link DiagramModel} representing
 * its visual graph structure.
 *
 * <p>The analyzer recursively traverses the step tree, creating appropriate
 * nodes and edges for each step type (simple, conditional, loop, parallel,
 * retry, timeout, saga).</p>
 *
 * <p>Each call to {@link #analyze(Workflow)} creates a fresh model with
 * independent ID counters, so the same analyzer instance can be reused.</p>
 */
public final class WorkflowAnalyzer {

    /**
     * Creates a new workflow analyzer.
     */
    public WorkflowAnalyzer() {
        // empty
    }

    /**
     * Analyzes a workflow and produces a diagram model.
     *
     * @param workflow the workflow to analyze
     * @return the diagram model with nodes and edges
     */
    public DiagramModel analyze(Workflow<?, ?, ?> workflow) {
        Objects.requireNonNull(workflow, "workflow must not be null");

        DiagramModel model = new DiagramModel();
        StepNameResolver nameResolver = new StepNameResolver();
        IdGenerator idGen = new IdGenerator();

        // Start node
        DiagramNode startNode = new DiagramNode(idGen.next("Start"), "Inicio", NodeType.START);
        model.addNode(startNode);

        // Process steps sequentially
        String previousId = startNode.getId();
        List<? extends IStepWorkflow<?, ?>> steps = workflow.getSteps();
        for (int i = 0; i < steps.size(); i++) {
            IStepWorkflow<?, ?> step = steps.get(i);
            AnalysisResult result = analyzeStep(step, model, nameResolver, idGen);
            model.addEdge(new DiagramEdge(previousId, result.entryId));
            previousId = result.exitId;
        }

        // End node
        DiagramNode endNode = new DiagramNode(idGen.next("End"), "Fim", NodeType.END);
        model.addNode(endNode);
        model.addEdge(new DiagramEdge(previousId, endNode.getId()));

        return model;
    }

    private AnalysisResult analyzeStep(IStepWorkflow<?, ?> step, DiagramModel model,
                                        StepNameResolver nameResolver, IdGenerator idGen) {
        if (step instanceof ConditionalStep) {
            return analyzeConditional((ConditionalStep<?, ?>) step, model, nameResolver, idGen);
        }
        if (step instanceof LoopStep) {
            return analyzeLoop((LoopStep<?, ?>) step, model, nameResolver, idGen);
        }
        if (step instanceof ParallelStep) {
            return analyzeParallel((ParallelStep<?, ?>) step, model, nameResolver, idGen);
        }
        if (step instanceof RetryStep) {
            return analyzeRetry((RetryStep<?, ?>) step, model, nameResolver, idGen);
        }
        if (step instanceof TimeoutStep) {
            return analyzeTimeout((TimeoutStep<?, ?>) step, model, nameResolver, idGen);
        }
        if (step instanceof SagaStep) {
            return analyzeSaga((SagaStep<?, ?>) step, model, nameResolver, idGen);
        }
        return analyzeSimple(step, model, nameResolver, idGen);
    }

    private AnalysisResult analyzeSimple(IStepWorkflow<?, ?> step, DiagramModel model,
                                          StepNameResolver nameResolver, IdGenerator idGen) {
        String label = nameResolver.resolve(step);
        String id = idGen.next("S");
        DiagramNode node = new DiagramNode(id, label, NodeType.STEP);
        model.addNode(node);
        return new AnalysisResult(id, id);
    }

    private AnalysisResult analyzeConditional(ConditionalStep<?, ?> step, DiagramModel model,
                                               StepNameResolver nameResolver, IdGenerator idGen) {
        String label = nameResolver.resolve(step);
        String condId = idGen.next("C");
        DiagramNode condNode = new DiagramNode(condId, label, NodeType.CONDITION);
        model.addNode(condNode);

        // True branch
        AnalysisResult trueResult = analyzeStep(step.getTrueBranch(), model, nameResolver, idGen);
        model.addEdge(new DiagramEdge(condId, trueResult.entryId, "Sim"));

        if (step.getFalseBranch() != null) {
            // False branch exists
            AnalysisResult falseResult = analyzeStep(step.getFalseBranch(), model, nameResolver, idGen);
            model.addEdge(new DiagramEdge(condId, falseResult.entryId, "Nao"));

            // Convergence join node
            String joinId = idGen.next("CJ");
            DiagramNode joinNode = new DiagramNode(joinId, "merge", NodeType.JOIN);
            model.addNode(joinNode);
            model.addEdge(new DiagramEdge(trueResult.exitId, joinId));
            model.addEdge(new DiagramEdge(falseResult.exitId, joinId));
            return new AnalysisResult(condId, joinId);
        } else {
            // No false branch: condition false goes directly to next
            String joinId = idGen.next("CJ");
            DiagramNode joinNode = new DiagramNode(joinId, "merge", NodeType.JOIN);
            model.addNode(joinNode);
            model.addEdge(new DiagramEdge(trueResult.exitId, joinId));
            model.addEdge(new DiagramEdge(condId, joinId, "Nao"));
            return new AnalysisResult(condId, joinId);
        }
    }

    private AnalysisResult analyzeLoop(LoopStep<?, ?> step, DiagramModel model,
                                        StepNameResolver nameResolver, IdGenerator idGen) {
        String label = nameResolver.resolve(step);
        String condId = idGen.next("L");
        DiagramNode condNode = new DiagramNode(condId, label, NodeType.CONDITION);
        model.addNode(condNode);

        // Body
        AnalysisResult bodyResult = analyzeStep(step.getBody(), model, nameResolver, idGen);
        model.addEdge(new DiagramEdge(condId, bodyResult.entryId, "Sim"));

        // Loop-back edge
        model.addEdge(new DiagramEdge(bodyResult.exitId, condId, "loop"));

        // Exit is the condition node (when condition is false, flow exits)
        return new AnalysisResult(condId, condId);
    }

    private AnalysisResult analyzeParallel(ParallelStep<?, ?> step, DiagramModel model,
                                            StepNameResolver nameResolver, IdGenerator idGen) {
        String label = nameResolver.resolve(step);

        // Fork node
        String forkId = idGen.next("F");
        DiagramNode forkNode = new DiagramNode(forkId, label, NodeType.FORK);
        model.addNode(forkNode);

        // Join node
        String joinId = idGen.next("J");
        String joinLabel = step.getJoinStrategy().name();
        DiagramNode joinNode = new DiagramNode(joinId, joinLabel, NodeType.JOIN);
        model.addNode(joinNode);

        // Branches
        for (IStepWorkflow<?, ?> branch : step.getSteps()) {
            AnalysisResult branchResult = analyzeStep(branch, model, nameResolver, idGen);
            model.addEdge(new DiagramEdge(forkId, branchResult.entryId));
            model.addEdge(new DiagramEdge(branchResult.exitId, joinId));
        }

        return new AnalysisResult(forkId, joinId);
    }

    private AnalysisResult analyzeRetry(RetryStep<?, ?> step, DiagramModel model,
                                         StepNameResolver nameResolver, IdGenerator idGen) {
        // Analyze delegate first
        AnalysisResult delegateResult = analyzeStep(step.getDelegate(), model, nameResolver, idGen);

        // Annotate the entry node with retry info
        int maxAttempts = step.getRetryPolicy().getMaxAttempts();
        String annotation = "retry " + maxAttempts + "x";
        annotateNode(model, delegateResult.entryId, annotation);

        return delegateResult;
    }

    private AnalysisResult analyzeTimeout(TimeoutStep<?, ?> step, DiagramModel model,
                                           StepNameResolver nameResolver, IdGenerator idGen) {
        // Analyze delegate first
        AnalysisResult delegateResult = analyzeStep(step.getDelegate(), model, nameResolver, idGen);

        // Annotate the entry node with timeout info
        long seconds = step.getTimeout().getSeconds();
        String annotation = "timeout " + seconds + "s";
        annotateNode(model, delegateResult.entryId, annotation);

        return delegateResult;
    }

    private AnalysisResult analyzeSaga(SagaStep<?, ?> step, DiagramModel model,
                                        StepNameResolver nameResolver, IdGenerator idGen) {
        // Action
        AnalysisResult actionResult = analyzeStep(step.getAction(), model, nameResolver, idGen);

        // Compensation node
        String compLabel = nameResolver.resolve(step.getCompensation());
        String compId = idGen.next("SC");
        DiagramNode compNode = new DiagramNode(compId, compLabel + " (compensation)", NodeType.STEP);
        model.addNode(compNode);

        // Annotated edge from action to compensation
        model.addEdge(new DiagramEdge(actionResult.entryId, compId, "compensate"));

        return actionResult;
    }

    /**
     * Annotates a node's label by appending text in parentheses.
     */
    private void annotateNode(DiagramModel model, String nodeId, String annotation) {
        for (DiagramNode n : model.getNodes()) {
            if (n.getId().equals(nodeId)) {
                String newLabel = n.getLabel() + " (" + annotation + ")";
                model.replaceNode(nodeId, new DiagramNode(n.getId(), newLabel, n.getType()));
                return;
            }
        }
    }

    /**
     * Holds the entry and exit node IDs for a sub-graph produced by analyzing a step.
     */
    private static final class AnalysisResult {
        final String entryId;
        final String exitId;

        AnalysisResult(String entryId, String exitId) {
            this.entryId = entryId;
            this.exitId = exitId;
        }
    }

    /**
     * Generates unique IDs with a prefix and sequential counter.
     */
    private static final class IdGenerator {
        private int counter;

        String next(String prefix) {
            counter++;
            return prefix + counter;
        }
    }
}
