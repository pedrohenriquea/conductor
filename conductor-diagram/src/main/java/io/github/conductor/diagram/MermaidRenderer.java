package io.github.conductor.diagram;

import java.util.Objects;

/**
 * Renders a {@link DiagramModel} in Mermaid flowchart format ({@code flowchart TD}).
 *
 * <p>Node shapes follow Mermaid syntax:</p>
 * <ul>
 *   <li>{@code ([text])} for START and END (stadium shape)</li>
 *   <li>{@code [text]} for STEP (rectangle)</li>
 *   <li>{@code {text}} for CONDITION (diamond/rhombus)</li>
 *   <li>{@code [[text]]} for FORK and JOIN (subroutine shape)</li>
 * </ul>
 *
 * <p>Edges use {@code -->} for unlabeled connections and {@code -->|label|}
 * for labeled ones.</p>
 */
public final class MermaidRenderer implements IDiagramRenderer {

    /**
     * Creates a new Mermaid renderer.
     */
    public MermaidRenderer() {
        // empty
    }

    /**
     * Renders the diagram model as a Mermaid flowchart string.
     *
     * @param model the diagram model to render
     * @return the Mermaid flowchart string
     */
    @Override
    public String render(DiagramModel model) {
        Objects.requireNonNull(model, "model must not be null");

        StringBuilder sb = new StringBuilder();
        sb.append("flowchart TD\n");

        // Render nodes
        for (DiagramNode node : model.getNodes()) {
            sb.append("    ");
            sb.append(renderNode(node));
            sb.append('\n');
        }

        // Render edges
        for (DiagramEdge edge : model.getEdges()) {
            sb.append("    ");
            sb.append(renderEdge(edge));
            sb.append('\n');
        }

        return sb.toString();
    }

    private String renderNode(DiagramNode node) {
        String id = node.getId();
        String label = node.getLabel();
        switch (node.getType()) {
            case START:
            case END:
                return id + "([" + label + "])";
            case STEP:
                return id + "[" + label + "]";
            case CONDITION:
                return id + "{" + label + "}";
            case FORK:
            case JOIN:
                return id + "[[" + label + "]]";
            default:
                return id + "[" + label + "]";
        }
    }

    private String renderEdge(DiagramEdge edge) {
        if (edge.getLabel() != null) {
            return edge.getFromId() + " -->|" + edge.getLabel() + "| " + edge.getToId();
        }
        return edge.getFromId() + " --> " + edge.getToId();
    }
}
