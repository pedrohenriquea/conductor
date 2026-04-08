package io.github.conductor.diagram;

import java.util.Objects;

/**
 * Immutable representation of a node in a workflow diagram.
 *
 * <p>Each node has a unique identifier, a display label, and a visual type
 * that determines how it is rendered (rectangle, diamond, etc.).</p>
 */
public final class DiagramNode {

    private final String id;
    private final String label;
    private final NodeType type;

    /**
     * Creates a new diagram node.
     *
     * @param id    the unique identifier for this node
     * @param label the display label
     * @param type  the visual type
     */
    public DiagramNode(String id, String label, NodeType type) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.label = Objects.requireNonNull(label, "label must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
    }

    /**
     * Returns the unique identifier of this node.
     *
     * @return the node id
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the display label.
     *
     * @return the label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Returns the visual type of this node.
     *
     * @return the node type
     */
    public NodeType getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DiagramNode that = (DiagramNode) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "DiagramNode{id='" + id + "', label='" + label + "', type=" + type + "}";
    }
}
