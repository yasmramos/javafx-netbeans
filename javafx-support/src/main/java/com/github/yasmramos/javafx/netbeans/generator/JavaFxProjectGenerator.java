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
 * Writes a complete Maven based JavaFX project to disk.
 *
 * <p>The class only depends on the JDK so it can be unit tested without a
 * running NetBeans platform.</p>
 */
public final class JavaFxProjectGenerator {

    private static final String TEMPLATE_ROOT = "/com/github/yasmramos/javafx/netbeans/templates/";

    private final TemplateEngine engine;
    private final Function<String, String> templates;

    public JavaFxProjectGenerator() {
        this(new TemplateEngine(), JavaFxProjectGenerator::loadTemplate);
    }

    JavaFxProjectGenerator(TemplateEngine engine, Function<String, String> templates) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    /**
     * Generates the project.
     *
     * @return the directory that contains the generated project
     * @throws IllegalArgumentException when the specification is invalid
     * @throws IOException when a file cannot be written
     */
    public Path generate(JavaFxProjectSpec spec, Path location) throws IOException {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(location, "location");

        List<String> errors = ProjectSpecValidator.validate(spec, location);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(System.lineSeparator(), errors));
        }

        Path root = location.resolve(spec.directoryName());
        Files.createDirectories(root);

        Map<String, Object> model = model(spec);

        write(root.resolve("pom.xml"), "pom.xml.tpl", model);
        write(root.resolve("README.md"), "README.md.tpl", model);
        write(root.resolve(".gitignore"), "gitignore.tpl", model);

        Path javaPackage = root.resolve("src/main/java").resolve(spec.packagePath());
        String appTemplate = spec.usesFxml() ? "App-fxml.java.tpl" : "App-basic.java.tpl";
        write(javaPackage.resolve("App.java"), appTemplate, model);

        if (spec.modular()) {
            write(root.resolve("src/main/java/module-info.java"), "module-info.java.tpl", model);
        }

        if (spec.usesFxml()) {
            write(javaPackage.resolve("AppController.java"), "AppController.java.tpl", model);

            Path resourcesPackage = root.resolve("src/main/resources").resolve(spec.packagePath());
            write(resourcesPackage.resolve("app.fxml"), "app.fxml.tpl", model);
            write(resourcesPackage.resolve("styles.css"), "styles.css.tpl", model);
        }

        return root;
    }

    private Map<String, Object> model(JavaFxProjectSpec spec) {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("name", spec.name());
        model.put("title", spec.title());
        model.put("group", spec.groupId());
        model.put("artifact", spec.artifactId());
        model.put("version", spec.version());
        model.put("package", spec.packageName());
        model.put("packagePath", spec.packagePath());
        model.put("javaVersion", spec.javaVersion());
        model.put("javafxVersion", spec.javaFxVersion());
        model.put("moduleName", spec.moduleName());
        model.put("mainClass", spec.mainClass());
        model.put("modular", spec.modular());
        model.put("fxml", spec.usesFxml());
        return model;
    }

    private void write(Path file, String templateName, Map<String, Object> model) throws IOException {
        String rendered = engine.render(templates.apply(templateName), model);
        Files.createDirectories(file.getParent());
        Files.writeString(file, rendered, StandardCharsets.UTF_8);
    }

    private static String loadTemplate(String name) {
        try (InputStream stream = JavaFxProjectGenerator.class.getResourceAsStream(TEMPLATE_ROOT + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing template: " + TEMPLATE_ROOT + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read template " + name, ex);
        }
    }
}
