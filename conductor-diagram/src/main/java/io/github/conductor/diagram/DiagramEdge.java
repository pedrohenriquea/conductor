package io.github.conductor.diagram;

import java.util.Objects;

/**
 * Immutable representation of a directed edge between two nodes in a workflow diagram.
 *
 * <p>An edge connects a source node ({@code fromId}) to a target node ({@code toId})
 * and may optionally carry a label (e.g., "Sim" / "Nao" for conditional branches).</p>
 */
public final class DiagramEdge {

    private final String fromId;
    private final String toId;
    private final String label;

    /**
     * Creates a new diagram edge with an optional label.
     *
     * @param fromId the source node id
     * @param toId   the target node id
     * @param label  the edge label, or {@code null} for no label
     */
    public DiagramEdge(String fromId, String toId, String label) {
        this.fromId = Objects.requireNonNull(fromId, "fromId must not be null");
        this.toId = Objects.requireNonNull(toId, "toId must not be null");
        this.label = label;
    }

    /**
     * Creates a new diagram edge without a label.
     *
     * @param fromId the source node id
     * @param toId   the target node id
     */
    public DiagramEdge(String fromId, String toId) {
        this(fromId, toId, null);
    }

    /**
     * Returns the source node id.
     *
     * @return the from id
     */
    public String getFromId() {
        return fromId;
    }

    /**
     * Returns the target node id.
     *
     * @return the to id
     */
    public String getToId() {
        return toId;
    }

    /**
     * Returns the edge label, or {@code null} if not set.
     *
     * @return the label or null
     */
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return "DiagramEdge{from='" + fromId + "', to='" + toId + "'" +
                (label != null ? ", label='" + label + "'" : "") + "}";
    }
}
