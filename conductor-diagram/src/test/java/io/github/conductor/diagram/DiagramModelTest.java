package io.github.conductor.diagram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiagramModelTest {

    @Test
    void shouldAddAndRetrieveNodes() {
        DiagramModel model = new DiagramModel();
        DiagramNode node = new DiagramNode("S1", "Step1", NodeType.STEP);
        model.addNode(node);

        assertEquals(1, model.getNodes().size());
        assertEquals("S1", model.getNodes().get(0).getId());
    }

    @Test
    void shouldAddAndRetrieveEdges() {
        DiagramModel model = new DiagramModel();
        DiagramEdge edge = new DiagramEdge("S1", "S2", "label");
        model.addEdge(edge);

        assertEquals(1, model.getEdges().size());
        assertEquals("S1", model.getEdges().get(0).getFromId());
        assertEquals("S2", model.getEdges().get(0).getToId());
        assertEquals("label", model.getEdges().get(0).getLabel());
    }

    @Test
    void shouldReturnUnmodifiableNodes() {
        DiagramModel model = new DiagramModel();
        model.addNode(new DiagramNode("S1", "Step1", NodeType.STEP));
        assertThrows(UnsupportedOperationException.class, () ->
                model.getNodes().add(new DiagramNode("S2", "Step2", NodeType.STEP)));
    }

    @Test
    void shouldReturnUnmodifiableEdges() {
        DiagramModel model = new DiagramModel();
        model.addEdge(new DiagramEdge("S1", "S2"));
        assertThrows(UnsupportedOperationException.class, () ->
                model.getEdges().add(new DiagramEdge("S3", "S4")));
    }

    @Test
    void shouldReplaceNode() {
        DiagramModel model = new DiagramModel();
        model.addNode(new DiagramNode("S1", "Old", NodeType.STEP));
        model.replaceNode("S1", new DiagramNode("S1", "New", NodeType.STEP));
        assertEquals("New", model.getNodes().get(0).getLabel());
    }

    @Test
    void shouldNotFailOnReplaceNonExistentNode() {
        DiagramModel model = new DiagramModel();
        model.replaceNode("X99", new DiagramNode("X99", "Label", NodeType.STEP));
        assertTrue(model.getNodes().isEmpty());
    }

    @Test
    void shouldThrowOnNullNode() {
        DiagramModel model = new DiagramModel();
        assertThrows(NullPointerException.class, () -> model.addNode(null));
    }

    @Test
    void shouldThrowOnNullEdge() {
        DiagramModel model = new DiagramModel();
        assertThrows(NullPointerException.class, () -> model.addEdge(null));
    }

    @Test
    void shouldThrowOnNullNodeIdForReplace() {
        DiagramModel model = new DiagramModel();
        assertThrows(NullPointerException.class, () ->
                model.replaceNode(null, new DiagramNode("S1", "L", NodeType.STEP)));
    }

    @Test
    void shouldThrowOnNullNewNodeForReplace() {
        DiagramModel model = new DiagramModel();
        assertThrows(NullPointerException.class, () ->
                model.replaceNode("S1", null));
    }
}
