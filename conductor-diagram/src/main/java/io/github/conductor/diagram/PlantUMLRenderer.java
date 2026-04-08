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
 * Renders a workflow as a PlantUML activity diagram.
 *
 * <p>Unlike {@link MermaidRenderer} which works on the flat {@link DiagramModel},
 * this renderer traverses the step tree directly because PlantUML activity syntax
 * is block-structured ({@code if/endif}, {@code while/endwhile}, {@code fork/end fork}).</p>
 *
 * <p>Output is wrapped in {@code @startuml} / {@code @enduml} blocks.</p>
 */
public final class PlantUMLRenderer implements IDiagramRenderer {

    private StepNameResolver nameResolver;

    /**
     * Creates a new PlantUML renderer.
     */
    public PlantUMLRenderer() {
        // empty
    }

    /**
     * Renders the given diagram model. Since PlantUML requires block structure,
     * this method is not suitable for PlantUML. Use {@link #render(Workflow)} instead.
     *
     * <p>This implementation renders a minimal diagram with just the node labels.</p>
     *
     * @param model the diagram model
     * @return a PlantUML string
     */
    @Override
    public String render(DiagramModel model) {
        Objects.requireNonNull(model, "model must not be null");
        StringBuilder sb = new StringBuilder();
        sb.append("@startuml\n");
        sb.append("start\n");
        for (DiagramNode node : model.getNodes()) {
            if (node.getType() == NodeType.START || node.getType() == NodeType.END) {
                continue;
            }
            if (node.getType() == NodeType.STEP) {
                sb.append(":").append(node.getLabel()).append(";\n");
            }
        }
        sb.append("stop\n");
        sb.append("@enduml\n");
        return sb.toString();
    }

    /**
     * Renders a workflow directly as a PlantUML activity diagram by traversing
     * the step tree. This produces proper block-structured output.
     *
     * @param workflow the workflow to render
     * @return the PlantUML diagram string
     */
    public String render(Workflow<?, ?, ?> workflow) {
        Objects.requireNonNull(workflow, "workflow must not be null");
        nameResolver = new StepNameResolver();
        StringBuilder sb = new StringBuilder();
        sb.append("@startuml\n");
        sb.append("start\n");

        for (IStepWorkflow<?, ?> step : workflow.getSteps()) {
            renderStep(step, sb, "");
        }

        sb.append("stop\n");
        sb.append("@enduml\n");
        return sb.toString();
    }

    private void renderStep(IStepWorkflow<?, ?> step, StringBuilder sb, String indent) {
        if (step instanceof ConditionalStep) {
            renderConditional((ConditionalStep<?, ?>) step, sb, indent);
        } else if (step instanceof LoopStep) {
            renderLoop((LoopStep<?, ?>) step, sb, indent);
        } else if (step instanceof ParallelStep) {
            renderParallel((ParallelStep<?, ?>) step, sb, indent);
        } else if (step instanceof RetryStep) {
            renderRetry((RetryStep<?, ?>) step, sb, indent);
        } else if (step instanceof TimeoutStep) {
            renderTimeout((TimeoutStep<?, ?>) step, sb, indent);
        } else if (step instanceof SagaStep) {
            renderSaga((SagaStep<?, ?>) step, sb, indent);
        } else {
            renderSimple(step, sb, indent);
        }
    }

    private void renderSimple(IStepWorkflow<?, ?> step, StringBuilder sb, String indent) {
        String label = nameResolver.resolve(step);
        sb.append(indent).append(":").append(label).append(";\n");
    }

    private void renderConditional(ConditionalStep<?, ?> step, StringBuilder sb, String indent) {
        String label = nameResolver.resolve(step);
        sb.append(indent).append("if (").append(label).append("?) then (sim)\n");
        renderStep(step.getTrueBranch(), sb, indent + "  ");
        if (step.getFalseBranch() != null) {
            sb.append(indent).append("else (nao)\n");
            renderStep(step.getFalseBranch(), sb, indent + "  ");
        }
        sb.append(indent).append("endif\n");
    }

    private void renderLoop(LoopStep<?, ?> step, StringBuilder sb, String indent) {
        String label = nameResolver.resolve(step);
        sb.append(indent).append("while (").append(label).append("?)\n");
        renderStep(step.getBody(), sb, indent + "  ");
        sb.append(indent).append("endwhile\n");
    }

    private void renderParallel(ParallelStep<?, ?> step, StringBuilder sb, String indent) {
        List<? extends IStepWorkflow<?, ?>> branches = step.getSteps();
        // consume the name resolver for parallel itself
        nameResolver.resolve(step);

        sb.append(indent).append("fork\n");
        for (int i = 0; i < branches.size(); i++) {
            if (i > 0) {
                sb.append(indent).append("fork again\n");
            }
            renderStep(branches.get(i), sb, indent + "  ");
        }
        sb.append(indent).append("end fork\n");
    }

    private void renderRetry(RetryStep<?, ?> step, StringBuilder sb, String indent) {
        renderStep(step.getDelegate(), sb, indent);
        int maxAttempts = step.getRetryPolicy().getMaxAttempts();
        sb.append(indent).append("note right\n");
        sb.append(indent).append("  retry ").append(maxAttempts).append("x\n");
        sb.append(indent).append("end note\n");
    }

    private void renderTimeout(TimeoutStep<?, ?> step, StringBuilder sb, String indent) {
        renderStep(step.getDelegate(), sb, indent);
        long seconds = step.getTimeout().getSeconds();
        sb.append(indent).append("note right\n");
        sb.append(indent).append("  timeout ").append(seconds).append("s\n");
        sb.append(indent).append("end note\n");
    }

    private void renderSaga(SagaStep<?, ?> step, StringBuilder sb, String indent) {
        renderStep(step.getAction(), sb, indent);
        String compLabel = nameResolver.resolve(step.getCompensation());
        sb.append(indent).append("note right\n");
        sb.append(indent).append("  saga: compensate with ").append(compLabel).append("\n");
        sb.append(indent).append("end note\n");
    }
}
