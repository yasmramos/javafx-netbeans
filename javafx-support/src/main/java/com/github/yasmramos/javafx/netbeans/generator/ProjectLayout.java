package com.github.yasmramos.javafx.netbeans.generator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Source and resource roots of a JavaFX project, independent of its build
 * system.
 */
public interface ProjectLayout {

    Path projectRoot();

    Path sourceRoot();

    List<Path> sourceRoots();

    Path resourceRoot();

    List<Path> resourceRoots();

    Path fxmlFile(String packageName, String className);

    Path controllerFile(String packageName, String className);

    static ProjectLayout forProject(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Path root = projectRoot.toAbsolutePath().normalize();
        if (Files.isRegularFile(root.resolve("pom.xml"))) {
            return MavenProjectLayout.forProject(root);
        }
        if (Files.isRegularFile(root.resolve("build.xml"))
                || Files.isRegularFile(root.resolve("nbproject/project.xml"))) {
            return AntProjectLayout.forProject(root);
        }
        return MavenProjectLayout.forProject(root);
    }
}
