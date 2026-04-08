package io.github.conductor.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IDescribableStepTest {

    @Test
    void shouldReturnDescriptionFromAnonymousImplementation() {
        IDescribableStep step = () -> "My custom description";
        assertEquals("My custom description", step.getDescription());
    }

    @Test
    void shouldReturnNullDescriptionFromAnonymousImplementation() {
        IDescribableStep step = () -> null;
        assertNull(step.getDescription());
    }

    @Test
    void shouldBeAssignableFromCompositeStepInterface() {
        // Verify the interface has the expected method
        assertDoesNotThrow(() -> IDescribableStep.class.getMethod("getDescription"));
    }
}
