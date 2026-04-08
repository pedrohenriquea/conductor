package io.github.conductor.diagram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiagramNodeTest {

    @Test
    void shouldCreateNode() {
        DiagramNode node = new DiagramNode("S1", "MyStep", NodeType.STEP);
        assertEquals("S1", node.getId());
        assertEquals("MyStep", node.getLabel());
        assertEquals(NodeType.STEP, node.getType());
    }

    @Test
    void shouldThrowOnNullId() {
        assertThrows(NullPointerException.class, () -> new DiagramNode(null, "L", NodeType.STEP));
    }

    @Test
    void shouldThrowOnNullLabel() {
        assertThrows(NullPointerException.class, () -> new DiagramNode("S1", null, NodeType.STEP));
    }

    @Test
    void shouldThrowOnNullType() {
        assertThrows(NullPointerException.class, () -> new DiagramNode("S1", "L", null));
    }

    @Test
    void shouldBeEqualById() {
        DiagramNode a = new DiagramNode("S1", "A", NodeType.STEP);
        DiagramNode b = new DiagramNode("S1", "B", NodeType.CONDITION);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void shouldNotBeEqualForDifferentIds() {
        DiagramNode a = new DiagramNode("S1", "A", NodeType.STEP);
        DiagramNode b = new DiagramNode("S2", "A", NodeType.STEP);
        assertNotEquals(a, b);
    }

    @Test
    void shouldNotBeEqualToNull() {
        DiagramNode a = new DiagramNode("S1", "A", NodeType.STEP);
        assertNotEquals(null, a);
    }

    @Test
    void shouldNotBeEqualToDifferentType() {
        DiagramNode a = new DiagramNode("S1", "A", NodeType.STEP);
        assertNotEquals("S1", a);
    }

    @Test
    void shouldHaveToString() {
        DiagramNode node = new DiagramNode("S1", "MyStep", NodeType.STEP);
        String str = node.toString();
        assertTrue(str.contains("S1"));
        assertTrue(str.contains("MyStep"));
        assertTrue(str.contains("STEP"));
    }
}
