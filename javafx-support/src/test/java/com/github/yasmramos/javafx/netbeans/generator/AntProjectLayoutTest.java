package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AntProjectLayoutTest {

    @TempDir
    Path projectRoot;

    @Test
    void usesConventionalAntRoots() throws Exception {
        Files.createDirectories(projectRoot.resolve("src"));
        Files.writeString(projectRoot.resolve("build.xml"), "<project/>");

        AntProjectLayout layout = AntProjectLayout.forProject(projectRoot);

        Path root = projectRoot.toAbsolutePath().normalize();
        assertEquals(root, layout.projectRoot());
        assertEquals(root.resolve("src"), layout.sourceRoot());
        assertEquals(root.resolve("resources"), layout.resourceRoot());
        assertEquals(root.resolve("resources/com/example/ui/LoginView.fxml"),
                layout.fxmlFile("com.example.ui", "LoginView"));
        assertEquals(root.resolve("src/com/example/ui/LoginViewController.java"),
                layout.controllerFile("com.example.ui", "LoginView"));
    }

    @Test
    void readsCustomRootsFromNbProject() throws Exception {
        Files.createDirectories(projectRoot.resolve("code"));
        Files.createDirectories(projectRoot.resolve("assets"));
        Files.createDirectories(projectRoot.resolve("nbproject"));
        Files.writeString(projectRoot.resolve("nbproject/project.xml"), """
                <project>
                    <properties>
                        <property name="src.dir">code</property>
                        <property name="resources.dir">assets</property>
                    </properties>
                </project>
                """);

        AntProjectLayout layout = AntProjectLayout.forProject(projectRoot);

        Path root = projectRoot.toAbsolutePath().normalize();
        assertEquals(root.resolve("code"), layout.sourceRoot());
        assertEquals(root.resolve("assets"), layout.resourceRoot());
    }

    @Test
    void fallsBackWhenNbProjectIsMalformed() throws Exception {
        Files.writeString(projectRoot.resolve("build.xml"), "<project/>");
        Files.createDirectories(projectRoot.resolve("nbproject"));
        Files.writeString(projectRoot.resolve("nbproject/project.xml"), "<project><broken>");

        AntProjectLayout layout = AntProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.toAbsolutePath().normalize().resolve("src"), layout.sourceRoot());
        assertEquals(projectRoot.toAbsolutePath().normalize().resolve("resources"),
                layout.resourceRoot());
    }
}
