package io.github.conductor.sample;

import net.sourceforge.plantuml.SourceStringReader;
import net.sourceforge.plantuml.FileFormatOption;
import net.sourceforge.plantuml.FileFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates PNG and SVG images from PlantUML source strings.
 */
final class DiagramImageGenerator {

    private static final Logger log = LoggerFactory.getLogger(DiagramImageGenerator.class);

    private DiagramImageGenerator() {
    }

    /**
     * Generates PNG and SVG image files from a PlantUML source string.
     *
     * @param pumlContent the PlantUML source
     * @param outputDir   the target directory
     * @param name        the file name (without extension)
     */
    static void generateImages(String pumlContent, Path outputDir, String name) {
        renderToFile(pumlContent, outputDir.resolve(name + ".png"), FileFormat.PNG);
        renderToFile(pumlContent, outputDir.resolve(name + ".svg"), FileFormat.SVG);
    }

    private static void renderToFile(String pumlContent, Path outputPath, FileFormat format) {
        SourceStringReader reader = new SourceStringReader(pumlContent);
        try (OutputStream out = Files.newOutputStream(outputPath)) {
            reader.outputImage(out, new FileFormatOption(format));
            log.debug("[DIAGRAMS] Gerado: {}", outputPath.getFileName());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar imagem: " + outputPath, e);
        }
    }
}
