package io.github.conductor.diagram;

/**
 * Contract for rendering a {@link DiagramModel} into a textual diagram format.
 *
 * <p>Implementations produce output strings in specific formats such as
 * Mermaid or PlantUML.</p>
 */
public interface IDiagramRenderer {

    /**
     * Renders the given diagram model into a textual representation.
     *
     * @param model the diagram model to render
     * @return the rendered diagram as a string
     */
    String render(DiagramModel model);
}
