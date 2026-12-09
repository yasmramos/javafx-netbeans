package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Creates an FXML view and its controller inside an existing Maven project.
 */
public final class FxmlDocumentGenerator {

    private static final String TEMPLATE_ROOT = "/com/github/yasmramos/javafx/netbeans/templates/";

    private final TemplateEngine engine;
    private final Function<String, String> templates;

    public FxmlDocumentGenerator() {
        this(new TemplateEngine(), FxmlDocumentGenerator::loadTemplate);
    }

    FxmlDocumentGenerator(TemplateEngine engine, Function<String, String> templates) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    /**
     * @return the generated FXML file
     * @throws IllegalArgumentException when the input is invalid or the files exist
     * @throws IOException when a file cannot be written
     */
    public Path generate(Path projectRoot, String packageName, String className) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);
        List<String> errors = FxmlDocumentValidator.validate(layout, packageName, className);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(System.lineSeparator(), errors));
        }

        String baseName = className.trim();
        String controller = baseName + "Controller";

        Map<String, Object> model = new LinkedHashMap<>();
        model.put("package", packageName.trim());
        model.put("controller", controller);
        model.put("fxmlName", baseName + ".fxml");
        model.put("title", Naming.humanize(baseName));

        Path fxml = layout.fxmlFile(packageName, baseName);
        Path javaFile = layout.controllerFile(packageName, baseName);

        write(javaFile, "FxmlController.java.tpl", model);
        write(fxml, "FxmlDocument.fxml.tpl", model);
        return fxml;
    }

    private void write(Path file, String templateName, Map<String, Object> model) throws IOException {
        String rendered = engine.render(templates.apply(templateName), model);
        Files.createDirectories(file.getParent());
        Files.writeString(file, rendered, StandardCharsets.UTF_8);
    }

    private static String loadTemplate(String name) {
        try (InputStream stream = FxmlDocumentGenerator.class.getResourceAsStream(TEMPLATE_ROOT + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing template: " + TEMPLATE_ROOT + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read template " + name, ex);
        }
    }
}
