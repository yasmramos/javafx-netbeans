package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates the values used to create an FXML document inside a project.
 */
public final class FxmlDocumentValidator {

    private FxmlDocumentValidator() {
    }

    public static List<String> validate(Path projectRoot, String packageName, String className) {
        if (projectRoot == null) {
            return List.of("Project folder is required.");
        }
        if (!Files.isDirectory(projectRoot)) {
            return List.of("Project folder does not exist.");
        }
        return validate(ProjectLayout.forProject(projectRoot), packageName, className);
    }

    static List<String> validate(ProjectLayout layout, String packageName, String className) {
        List<String> errors = new ArrayList<>();
        if (!Files.isDirectory(layout.projectRoot())) {
            errors.add("Project folder does not exist.");
        } else if (!Files.exists(layout.projectRoot().resolve("pom.xml"))
                && !Files.exists(layout.projectRoot().resolve("build.xml"))
                && !Files.exists(layout.projectRoot().resolve("nbproject/project.xml"))
                && !Files.isDirectory(layout.sourceRoot())) {
            errors.add("Select the root of a Maven or Ant project "
                    + "(pom.xml, build.xml or source folder not found).");
        }
        if (!JavaNames.isValidPackage(packageName)) {
            errors.add("Package is not a valid Java package.");
        }
        if (!JavaNames.isValidClassName(className)) {
            errors.add("Class name is not a valid Java identifier.");
        }
        if (errors.isEmpty()) {
            validateFiles(layout, packageName, className, errors);
        }
        return errors;
    }

    private static void validateFiles(ProjectLayout layout, String packageName, String className,
            List<String> errors) {
        Path fxml = layout.fxmlFile(packageName, className);
        Path controller = layout.controllerFile(packageName, className);
        if (Files.exists(fxml)) {
            errors.add("File '" + fxml.getFileName() + "' already exists.");
        }
        if (Files.exists(controller)) {
            errors.add("File '" + controller.getFileName() + "' already exists.");
        }
    }

    public static Path fxmlFile(Path projectRoot, String packageName, String className) {
        return ProjectLayout.forProject(projectRoot).fxmlFile(packageName, className);
    }

    public static Path controllerFile(Path projectRoot, String packageName, String className) {
        return ProjectLayout.forProject(projectRoot).controllerFile(packageName, className);
    }
}
