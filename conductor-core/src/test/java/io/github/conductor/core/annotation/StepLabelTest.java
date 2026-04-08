package io.github.conductor.core.annotation;

import io.github.conductor.core.IStepWorkflow;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StepLabelTest {

    @StepLabel("Validar Pedido")
    static class AnnotatedStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class UnannotatedStep implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    @Test
    void shouldBeAccessibleAtRuntimeViaReflection() {
        StepLabel label = AnnotatedStep.class.getAnnotation(StepLabel.class);
        assertNotNull(label);
        assertEquals("Validar Pedido", label.value());
    }

    @Test
    void shouldReturnNullWhenAnnotationNotPresent() {
        StepLabel label = UnannotatedStep.class.getAnnotation(StepLabel.class);
        assertNull(label);
    }

    @Test
    void shouldBeApplicableToType() {
        assertTrue(StepLabel.class.isAnnotation());
        assertNotNull(StepLabel.class.getAnnotation(java.lang.annotation.Retention.class));
        assertEquals(java.lang.annotation.RetentionPolicy.RUNTIME,
                StepLabel.class.getAnnotation(java.lang.annotation.Retention.class).value());
        assertNotNull(StepLabel.class.getAnnotation(java.lang.annotation.Target.class));
        assertArrayEquals(new java.lang.annotation.ElementType[]{java.lang.annotation.ElementType.TYPE},
                StepLabel.class.getAnnotation(java.lang.annotation.Target.class).value());
    }
}
