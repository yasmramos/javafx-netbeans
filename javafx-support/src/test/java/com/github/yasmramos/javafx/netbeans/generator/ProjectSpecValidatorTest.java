package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectSpecValidatorTest {

    @TempDir
    Path tempDir;

    private static JavaFxProjectSpec validSpec() {
        return new JavaFxProjectSpec("demo", "com.example", "demo", "1.0.0-SNAPSHOT",
                "com.example.demo", 21, "21.0.13", JavaFxTemplate.FXML, true);
    }

    @Test
    void acceptsAValidSpecification() {
        assertTrue(ProjectSpecValidator.validate(validSpec(), tempDir).isEmpty());
    }

    @Test
    void rejectsPathSeparatorsInProjectName() {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("../evil", "com.example", "demo",
                "1.0.0", "com.example.demo", 21, "21.0.13", JavaFxTemplate.BASIC, true);
        assertFalse(ProjectSpecValidator.validate(spec, tempDir).isEmpty());
    }

    @Test
    void rejectsInvalidPackageSegments() {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0", "com.example.9demo", 21, "21.0.13", JavaFxTemplate.BASIC, true);
        assertFalse(ProjectSpecValidator.validate(spec, tempDir).isEmpty());
    }

    @Test
    void rejectsJavaKeywordsAsPackageSegments() {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0", "com.example.class", 21, "21.0.13", JavaFxTemplate.BASIC, true);
        assertFalse(ProjectSpecValidator.validate(spec, tempDir).isEmpty());
    }

    @Test
    void rejectsJavaOlderThan17() {
        JavaFxProjectSpec spec = new JavaFxProjectSpec("demo", "com.example", "demo",
                "1.0.0", "com.example.demo", 11, "21.0.13", JavaFxTemplate.BASIC, true);
        List<String> errors = ProjectSpecValidator.validate(spec, tempDir);
        assertFalse(errors.isEmpty());
    }

    @Test
    void rejectsNonEmptyTargetDirectory() throws Exception {
        Path target = Files.createDirectories(tempDir.resolve("demo"));
        Files.writeString(target.resolve("keep.txt"), "content");
        assertFalse(ProjectSpecValidator.validate(validSpec(), tempDir).isEmpty());
    }

    @Test
    void acceptsAnEmptyTargetDirectory() throws Exception {
        Files.createDirectories(tempDir.resolve("demo"));
        assertTrue(ProjectSpecValidator.validate(validSpec(), tempDir).isEmpty());
    }
}
