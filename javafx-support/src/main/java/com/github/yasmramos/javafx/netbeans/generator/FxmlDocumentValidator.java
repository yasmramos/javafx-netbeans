package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates the values used to create an FXML document inside a Maven project.
 */
public final class FxmlDocumentValidator {

    private FxmlDocumentValidator() {
    }

    public static List<String> validate(Path projectRoot, String packageName, String className) {
        List<String> errors = new ArrayList<>();

        if (projectRoot == null) {
            errors.add("Project folder is required.");
        } else if (!Files.isDirectory(projectRoot)) {
            errors.add("Project folder does not exist.");
        } else if (!Files.exists(projectRoot.resolve("pom.xml"))
                && !Files.isDirectory(projectRoot.resolve("src/main/java"))) {
            errors.add("Select the root of a Maven project (pom.xml or src/main/java not found).");
        }

        if (!JavaNames.isValidPackage(packageName)) {
            errors.add("Package is not a valid Java package.");
        }
        if (!JavaNames.isValidClassName(className)) {
            errors.add("Class name is not a valid Java identifier.");
        }

        if (errors.isEmpty()) {
            Path fxml = fxmlFile(projectRoot, packageName, className);
            Path controller = controllerFile(projectRoot, packageName, className);
            if (Files.exists(fxml)) {
                errors.add("File '" + fxml.getFileName() + "' already exists.");
            }
            if (Files.exists(controller)) {
                errors.add("File '" + controller.getFileName() + "' already exists.");
            }
        }
        return errors;
    }

    public static Path fxmlFile(Path projectRoot, String packageName, String className) {
        return projectRoot.resolve("src/main/resources")
                .resolve(packageName.replace('.', '/'))
                .resolve(className.trim() + ".fxml");
    }

    public static Path controllerFile(Path projectRoot, String packageName, String className) {
        return projectRoot.resolve("src/main/java")
                .resolve(packageName.replace('.', '/'))
                .resolve(className.trim() + "Controller.java");
    }
}
