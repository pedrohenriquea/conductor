package io.github.conductor.diagram;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents the complete graph model of a workflow diagram.
 *
 * <p>A {@code DiagramModel} aggregates a list of {@link DiagramNode nodes}
 * and a list of {@link DiagramEdge edges} that together describe the visual
 * structure of a workflow.</p>
 *
 * <p>Nodes and edges are added via {@link #addNode(DiagramNode)} and
 * {@link #addEdge(DiagramEdge)}. The getters return unmodifiable views.</p>
 */
public final class DiagramModel {

    private final List<DiagramNode> nodes = new ArrayList<>();
    private final List<DiagramEdge> edges = new ArrayList<>();

    /**
     * Creates an empty diagram model.
     */
    public DiagramModel() {
        // empty
    }

    /**
     * Adds a node to the model.
     *
     * @param node the node to add
     */
    public void addNode(DiagramNode node) {
        Objects.requireNonNull(node, "node must not be null");
        nodes.add(node);
    }

    /**
     * Adds an edge to the model.
     *
     * @param edge the edge to add
     */
    public void addEdge(DiagramEdge edge) {
        Objects.requireNonNull(edge, "edge must not be null");
        edges.add(edge);
    }

    /**
     * Returns an unmodifiable list of all nodes in this model.
     *
     * @return the nodes
     */
    public List<DiagramNode> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    /**
     * Replaces a node with the given ID by a new node.
     * If no node with the given ID exists, nothing happens.
     *
     * @param nodeId  the ID of the node to replace
     * @param newNode the replacement node
     */
    public void replaceNode(String nodeId, DiagramNode newNode) {
        Objects.requireNonNull(nodeId, "nodeId must not be null");
        Objects.requireNonNull(newNode, "newNode must not be null");
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).getId().equals(nodeId)) {
                nodes.set(i, newNode);
                return;
            }
        }
    }

    /**
     * Returns an unmodifiable list of all edges in this model.
     *
     * @return the edges
     */
    public List<DiagramEdge> getEdges() {
        return Collections.unmodifiableList(edges);
    }
}
