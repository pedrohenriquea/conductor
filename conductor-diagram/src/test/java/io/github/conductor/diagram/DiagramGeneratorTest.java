package io.github.conductor.diagram;

import io.github.conductor.core.IStepWorkflow;
import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiagramGeneratorTest {

    private DiagramGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new DiagramGenerator();
    }

    static class StepA implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    static class StepB implements IStepWorkflow<String, String> {
        @Override
        public void execute(String context) {}
    }

    @SafeVarargs
    private final Workflow<String, String, String> buildWorkflow(IStepWorkflow<String, String>... steps) {
        IWorkflow<String, String, String> def = new IWorkflow<String, String, String>() {
            @Override
            public String createContext(String input) { return input; }
            @Override
            public Workflow<String, String, String> configure() { return null; }
            @Override
            public String buildOutput(String context) { return context; }
        };
        Workflow.Builder<String, String, String> builder = Workflow.builder(def);
        for (IStepWorkflow<String, String> step : steps) {
            builder.addStep(step);
        }
        return builder.build();
    }

    @Test
    void shouldGenerateMermaid() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA(), new StepB());
        String result = generator.mermaid(wf);
        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertTrue(result.contains("flowchart TD"));
        assertTrue(result.contains("StepA"));
        assertTrue(result.contains("StepB"));
    }

    @Test
    void shouldGeneratePlantUml() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA(), new StepB());
        String result = generator.plantuml(wf);
        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertTrue(result.contains("@startuml"));
        assertTrue(result.contains("@enduml"));
        assertTrue(result.contains("StepA"));
        assertTrue(result.contains("StepB"));
    }

    @Test
    void shouldGenerateViaFormatEnum() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA());

        String mermaid = generator.generate(wf, DiagramFormat.MERMAID);
        assertTrue(mermaid.contains("flowchart TD"));

        String plantuml = generator.generate(wf, DiagramFormat.PLANTUML);
        assertTrue(plantuml.contains("@startuml"));
    }

    @Test
    void shouldGenerateViaStaticHelpers() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA());

        String mermaid = DiagramGenerator.toMermaid(wf);
        assertTrue(mermaid.contains("flowchart TD"));

        String plantuml = DiagramGenerator.toPlantUML(wf);
        assertTrue(plantuml.contains("@startuml"));
    }

    @Test
    void shouldThrowOnNullWorkflowForMermaid() {
        assertThrows(NullPointerException.class, () -> generator.mermaid(null));
    }

    @Test
    void shouldThrowOnNullWorkflowForPlantuml() {
        assertThrows(NullPointerException.class, () -> generator.plantuml(null));
    }

    @Test
    void shouldThrowOnNullWorkflowForGenerate() {
        assertThrows(NullPointerException.class, () -> generator.generate(null, DiagramFormat.MERMAID));
    }

    @Test
    void shouldThrowOnNullFormatForGenerate() {
        Workflow<String, String, String> wf = buildWorkflow(new StepA());
        assertThrows(NullPointerException.class, () -> generator.generate(wf, null));
    }

    @Test
    void shouldThrowOnNullForStaticMermaid() {
        assertThrows(NullPointerException.class, () -> DiagramGenerator.toMermaid(null));
    }

    @Test
    void shouldThrowOnNullForStaticPlantuml() {
        assertThrows(NullPointerException.class, () -> DiagramGenerator.toPlantUML(null));
    }
}
