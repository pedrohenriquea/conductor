package io.github.conductor.sample;

import io.github.conductor.core.IWorkflow;
import io.github.conductor.core.Workflow;
import io.github.conductor.diagram.DiagramFileWriter;
import io.github.conductor.diagram.DiagramGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Map;

/**
 * Generates diagram files for all registered workflows and shuts down.
 *
 * <p>Activated only with the {@code diagrams} Spring profile:</p>
 * <pre>
 * mvn spring-boot:run -pl conductor-sample -Dspring-boot.run.profiles=diagrams
 * </pre>
 */
@Component
@Profile("diagrams")
public class DiagramGeneratorRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DiagramGeneratorRunner.class);
    private static final Path DEFAULT_OUTPUT_DIR = Path.of("../docs/diagrams");

    private final Map<String, IWorkflow> workflows;
    private final ConfigurableApplicationContext context;

    @SuppressWarnings("rawtypes")
    public DiagramGeneratorRunner(Map<String, IWorkflow> workflows,
                                  ConfigurableApplicationContext context) {
        this.workflows = workflows;
        this.context = context;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override
    public void run(String... args) {
        Path outputDir = resolveOutputDir(args);
        DiagramFileWriter writer = new DiagramFileWriter(outputDir);

        log.info("[DIAGRAMS] Gerando diagramas em: {}", outputDir.toAbsolutePath());

        for (Map.Entry<String, IWorkflow> entry : workflows.entrySet()) {
            String beanName = entry.getKey();
            IWorkflow definition = entry.getValue();

            String workflowName = definition.getClass().getSimpleName();
            Workflow<?, ?, ?> workflow = definition.configure();

            writer.write(workflowName, workflow);

            String puml = new DiagramGenerator().plantuml(workflow);
            DiagramImageGenerator.generateImages(puml, outputDir, workflowName);

            log.info("[DIAGRAMS] {} -> {}.md, {}.puml, {}.png, {}.svg",
                    beanName, workflowName, workflowName, workflowName, workflowName);
        }

        log.info("[DIAGRAMS] Concluido. {} workflow(s) processado(s).", workflows.size());
        context.close();
    }

    private Path resolveOutputDir(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--output=")) {
                return Path.of(arg.substring("--output=".length()));
            }
        }
        return DEFAULT_OUTPUT_DIR;
    }
}
