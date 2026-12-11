package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaFxProjectGeneratorTest {

    @TempDir
    Path tempDir;

    private final JavaFxProjectGenerator generator = new JavaFxProjectGenerator();

    @Test
    void generatesBasicModularProject() throws Exception {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0-SNAPSHOT", "com.example.demo", 21, "21.0.13",
                JavaFxTemplate.BASIC, true);

        Path root = generator.generate(spec, tempDir);

        assertTrue(Files.isRegularFile(root.resolve("pom.xml")));
        assertFalse(Files.exists(root.resolve("build.xml")));
        assertTrue(Files.isRegularFile(root.resolve("README.md")));
        assertTrue(Files.isRegularFile(root.resolve(".gitignore")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/java/module-info.java")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/java/com/example/demo/App.java")));
        assertFalse(Files.exists(root.resolve("src/main/java/com/example/demo/AppController.java")));
        assertFalse(Files.exists(root.resolve("src/main/resources/com/example/demo/app.fxml")));

        String pom = Files.readString(root.resolve("pom.xml"));
        assertTrue(pom.contains("<artifactId>javafx-controls</artifactId>"));
        assertFalse(pom.contains("javafx-fxml"));
        assertTrue(pom.contains("<mainClass>com.example.demo/com.example.demo.App</mainClass>"));

        String moduleInfo = Files.readString(root.resolve("src/main/java/module-info.java"));
        assertTrue(moduleInfo.contains("module com.example.demo"));
        assertFalse(moduleInfo.contains("javafx.fxml"));
        assertNoTemplateMarkers(root);
    }

    @Test
    void generatesFxmlNonModularProject() throws Exception {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0-SNAPSHOT", "com.example.demo", 21, "21.0.13",
                JavaFxTemplate.FXML, false);

        Path root = generator.generate(spec, tempDir);

        assertFalse(Files.exists(root.resolve("src/main/java/module-info.java")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/java/com/example/demo/App.java")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/java/com/example/demo/AppController.java")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/resources/com/example/demo/app.fxml")));
        assertTrue(Files.isRegularFile(root.resolve("src/main/resources/com/example/demo/styles.css")));

        String pom = Files.readString(root.resolve("pom.xml"));
        assertTrue(pom.contains("<artifactId>javafx-fxml</artifactId>"));
        assertTrue(pom.contains("<mainClass>com.example.demo.App</mainClass>"));

        String fxml = Files.readString(root.resolve("src/main/resources/com/example/demo/app.fxml"));
        assertTrue(fxml.contains("fx:controller=\"com.example.demo.AppController\""));
        assertNoTemplateMarkers(root);
    }

    @Test
    void generatesAntFxmlProject() throws Exception {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0-SNAPSHOT", "com.example.demo", 21, "21.0.13",
                JavaFxTemplate.FXML, false, BuildSystem.ANT);

        Path root = generator.generate(spec, tempDir);

        assertFalse(Files.exists(root.resolve("pom.xml")));
        assertTrue(Files.isRegularFile(root.resolve("build.xml")));
        assertTrue(Files.isRegularFile(root.resolve("nbproject/project.xml")));
        assertTrue(Files.isRegularFile(root.resolve("src/com/example/demo/App.java")));
        assertTrue(Files.isRegularFile(root.resolve("src/com/example/demo/AppController.java")));
        assertTrue(Files.isRegularFile(root.resolve("resources/com/example/demo/app.fxml")));
        assertFalse(Files.exists(root.resolve("src/main/java")));

        String build = Files.readString(root.resolve("build.xml"));
        assertTrue(build.contains("javafx-fxml-${javafx.version}-${javafx.platform}.jar"));
        assertTrue(build.contains("--add-modules ${javafx.modules}"));
        assertTrue(build.contains("value=\"com.example.demo.App\""));
        assertTrue(build.contains("<target name=\"debug\""));
        assertTrue(build.contains("javafx.args"));
        assertTrue(build.contains("javafx.vmargs"));

        String project = Files.readString(root.resolve("nbproject/project.xml"));
        assertTrue(project.contains("org.netbeans.modules.ant.freeform"));
        assertTrue(project.contains("<location>src</location>"));
        assertTrue(project.contains("javafx-fxml-21.0.13-"));

        assertNoTemplateMarkers(root);
    }

    @Test
    void rejectsInvalidSpecification() {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0", "com.example.demo", 11, "21.0.13", JavaFxTemplate.BASIC, true);
        assertThrows(IllegalArgumentException.class, () -> generator.generate(spec, tempDir));
    }

    @Test
    void defaultNamingProducesUsableCoordinates() {
        assertEquals("my-app", Naming.defaultArtifactId("My App"));
        assertEquals("com.example.myapp", Naming.defaultPackage("My App"));
        assertEquals("com.example.app123", Naming.defaultPackage("123"));
    }

    private static void assertNoTemplateMarkers(Path root) throws Exception {
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String content = Files.readString(file);
                assertFalse(content.contains("{{"), "Unrendered template marker in " + file);
                assertFalse(content.contains("}}"), "Unrendered template marker in " + file);
            }
        }
    }
}
