package io.github.conductor.diagram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiagramEdgeTest {

    @Test
    void shouldCreateEdgeWithLabel() {
        DiagramEdge edge = new DiagramEdge("S1", "S2", "Sim");
        assertEquals("S1", edge.getFromId());
        assertEquals("S2", edge.getToId());
        assertEquals("Sim", edge.getLabel());
    }

    @Test
    void shouldCreateEdgeWithoutLabel() {
        DiagramEdge edge = new DiagramEdge("S1", "S2");
        assertEquals("S1", edge.getFromId());
        assertEquals("S2", edge.getToId());
        assertNull(edge.getLabel());
    }

    @Test
    void shouldThrowOnNullFromId() {
        assertThrows(NullPointerException.class, () -> new DiagramEdge(null, "S2"));
    }

    @Test
    void shouldThrowOnNullToId() {
        assertThrows(NullPointerException.class, () -> new DiagramEdge("S1", null));
    }

    @Test
    void shouldHaveToStringWithLabel() {
        DiagramEdge edge = new DiagramEdge("S1", "S2", "Sim");
        String str = edge.toString();
        assertTrue(str.contains("S1"));
        assertTrue(str.contains("S2"));
        assertTrue(str.contains("Sim"));
    }

    @Test
    void shouldHaveToStringWithoutLabel() {
        DiagramEdge edge = new DiagramEdge("S1", "S2");
        String str = edge.toString();
        assertTrue(str.contains("S1"));
        assertTrue(str.contains("S2"));
        assertFalse(str.contains("label"));
    }
}
