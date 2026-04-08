package io.github.conductor.diagram;

import io.github.conductor.core.Workflow;

import java.util.Objects;

/**
 * Main entry point for generating visual diagrams from {@link Workflow} definitions.
 *
 * <p>Supports Mermaid and PlantUML output formats. Usage:</p>
 * <pre>{@code
 * DiagramGenerator generator = new DiagramGenerator();
 * String mermaid = generator.mermaid(workflow);
 * String plantuml = generator.plantuml(workflow);
 * }</pre>
 *
 * <p>For one-liner convenience, static helpers are available:</p>
 * <pre>{@code
 * String mermaid = DiagramGenerator.toMermaid(workflow);
 * String plantuml = DiagramGenerator.toPlantUML(workflow);
 * }</pre>
 */
public final class DiagramGenerator {

    private final WorkflowAnalyzer analyzer;

    /**
     * Creates a new diagram generator.
     */
    public DiagramGenerator() {
        this.analyzer = new WorkflowAnalyzer();
    }

    /**
     * Generates a Mermaid flowchart from the given workflow.
     *
     * @param workflow the workflow to render
     * @return the Mermaid diagram as a string
     * @throws NullPointerException if workflow is null
     */
    public String mermaid(Workflow<?, ?, ?> workflow) {
        Objects.requireNonNull(workflow, "workflow must not be null");
        DiagramModel model = analyzer.analyze(workflow);
        return new MermaidRenderer().render(model);
    }

    /**
     * Generates a PlantUML activity diagram from the given workflow.
     *
     * @param workflow the workflow to render
     * @return the PlantUML diagram as a string
     * @throws NullPointerException if workflow is null
     */
    public String plantuml(Workflow<?, ?, ?> workflow) {
        Objects.requireNonNull(workflow, "workflow must not be null");
        return new PlantUMLRenderer().render(workflow);
    }

    /**
     * Generates a diagram in the specified format.
     *
     * @param workflow the workflow to render
     * @param format   the desired output format
     * @return the diagram as a string
     * @throws NullPointerException if workflow or format is null
     */
    public String generate(Workflow<?, ?, ?> workflow, DiagramFormat format) {
        Objects.requireNonNull(workflow, "workflow must not be null");
        Objects.requireNonNull(format, "format must not be null");
        switch (format) {
            case MERMAID:
                return mermaid(workflow);
            case PLANTUML:
                return plantuml(workflow);
            default:
                throw new IllegalArgumentException("Unsupported format: " + format);
        }
    }

    /**
     * Static helper to generate a Mermaid diagram in a single call.
     *
     * @param workflow the workflow to render
     * @return the Mermaid diagram as a string
     * @throws NullPointerException if workflow is null
     */
    public static String toMermaid(Workflow<?, ?, ?> workflow) {
        return new DiagramGenerator().mermaid(workflow);
    }

    /**
     * Static helper to generate a PlantUML diagram in a single call.
     *
     * @param workflow the workflow to render
     * @return the PlantUML diagram as a string
     * @throws NullPointerException if workflow is null
     */
    public static String toPlantUML(Workflow<?, ?, ?> workflow) {
        return new DiagramGenerator().plantuml(workflow);
    }
}
