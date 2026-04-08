package io.github.conductor.diagram;

import io.github.conductor.core.Workflow;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Writes diagram files to disk from {@link Workflow} instances.
 *
 * <p>Generates Mermaid ({@code .md}) and PlantUML ({@code .puml}) files
 * in a target directory, using the workflow name as the file name.</p>
 *
 * <p>Usage:</p>
 * <pre>{@code
 * DiagramFileWriter writer = new DiagramFileWriter(Path.of("docs/diagrams"));
 * writer.write("OrderProcessing", workflow);
 * // produces: docs/diagrams/OrderProcessing.md
 * //           docs/diagrams/OrderProcessing.puml
 * }</pre>
 */
public final class DiagramFileWriter {

    private final Path outputDir;
    private final DiagramGenerator generator;

    /**
     * Creates a writer that outputs diagrams to the specified directory.
     *
     * @param outputDir the target directory (created automatically if absent)
     */
    public DiagramFileWriter(Path outputDir) {
        this.outputDir = Objects.requireNonNull(outputDir, "outputDir must not be null");
        this.generator = new DiagramGenerator();
    }

    /**
     * Generates and writes Mermaid and PlantUML diagram files for a workflow.
     *
     * @param name     the file name (without extension), typically the workflow class name
     * @param workflow the configured workflow instance
     * @throws UncheckedIOException if writing fails
     */
    public void write(String name, Workflow<?, ?, ?> workflow) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(workflow, "workflow must not be null");

        ensureDirectory();

        String mermaid = generator.mermaid(workflow);
        String plantuml = generator.plantuml(workflow);

        writeFile(outputDir.resolve(name + ".md"), wrapMermaid(name, mermaid));
        writeFile(outputDir.resolve(name + ".puml"), plantuml);
    }

    /**
     * Generates and writes a diagram file in a single format.
     *
     * @param name     the file name (without extension)
     * @param workflow the configured workflow instance
     * @param format   the desired output format
     * @throws UncheckedIOException if writing fails
     */
    public void write(String name, Workflow<?, ?, ?> workflow, DiagramFormat format) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(workflow, "workflow must not be null");
        Objects.requireNonNull(format, "format must not be null");

        ensureDirectory();

        String content = generator.generate(workflow, format);
        String extension = format == DiagramFormat.MERMAID ? ".md" : ".puml";

        if (format == DiagramFormat.MERMAID) {
            content = wrapMermaid(name, content);
        }

        writeFile(outputDir.resolve(name + extension), content);
    }

    private String wrapMermaid(String name, String mermaid) {
        return "# " + name + "\n\n```mermaid\n" + mermaid + "\n```\n";
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create output directory: " + outputDir, e);
        }
    }

    private void writeFile(Path path, String content) {
        try {
            Files.writeString(path, content);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write diagram file: " + path, e);
        }
    }
}
