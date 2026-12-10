package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FxmlDocumentGeneratorTest {

    @TempDir
    Path projectRoot;

    private final FxmlDocumentGenerator generator = new FxmlDocumentGenerator();

    private void createMavenLayout() throws Exception {
        Files.createDirectories(projectRoot.resolve("src/main/java"));
        Files.writeString(projectRoot.resolve("pom.xml"), "<project/>");
    }

    @Test
    void generatesFxmlAndController() throws Exception {
        createMavenLayout();

        Path fxml = generator.generate(projectRoot, "com.example.ui", "LoginView");

        Path controller = projectRoot.resolve("src/main/java/com/example/ui/LoginViewController.java");
        assertTrue(Files.isRegularFile(fxml));
        assertTrue(Files.isRegularFile(controller));
        assertEquals(projectRoot.resolve("src/main/resources/com/example/ui/LoginView.fxml"), fxml);

        String fxmlText = Files.readString(fxml);
        assertTrue(fxmlText.contains("fx:controller=\"com.example.ui.LoginViewController\""));

        String controllerText = Files.readString(controller);
        assertTrue(controllerText.contains("package com.example.ui;"));
        assertTrue(controllerText.contains("public class LoginViewController"));
        assertTrue(controllerText.contains("Hello from Login View!"));
        assertFalse(controllerText.contains("{{"));
    }

    @Test
    void generatesFxmlAndControllerInCustomMavenLayout() throws Exception {
        Files.createDirectories(projectRoot.resolve("code"));
        Files.createDirectories(projectRoot.resolve("assets"));
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <build>
                        <sourceDirectory>code</sourceDirectory>
                        <resources>
                            <resource>
                                <directory>assets</directory>
                            </resource>
                        </resources>
                    </build>
                </project>
                """);

        Path fxml = generator.generate(projectRoot, "com.example.ui", "LoginView");

        Path controller = projectRoot.resolve("code/com/example/ui/LoginViewController.java");
        assertTrue(Files.isRegularFile(fxml));
        assertTrue(Files.isRegularFile(controller));
        assertEquals(projectRoot.resolve("assets/com/example/ui/LoginView.fxml"), fxml);
        assertTrue(Files.readString(fxml).contains("fx:controller=\"com.example.ui.LoginViewController\""));
        assertTrue(Files.readString(controller).contains("package com.example.ui;"));
    }

    @Test
    void generatesFxmlAndControllerInAntLayout() throws Exception {
        Files.createDirectories(projectRoot.resolve("src"));
        Files.createDirectories(projectRoot.resolve("resources"));
        Files.writeString(projectRoot.resolve("build.xml"), "<project/>");

        Path fxml = generator.generate(projectRoot, "com.example.ui", "LoginView");

        Path controller = projectRoot.resolve("src/com/example/ui/LoginViewController.java");
        assertTrue(Files.isRegularFile(fxml));
        assertTrue(Files.isRegularFile(controller));
        assertEquals(projectRoot.resolve("resources/com/example/ui/LoginView.fxml"), fxml);
        assertTrue(Files.readString(fxml).contains("fx:controller=\"com.example.ui.LoginViewController\""));
    }

    @Test
    void refusesToOverwriteExistingFiles() throws Exception {
        createMavenLayout();
        generator.generate(projectRoot, "com.example.ui", "LoginView");
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(projectRoot, "com.example.ui", "LoginView"));
    }

    @Test
    void rejectsInvalidClassName() throws Exception {
        createMavenLayout();
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(projectRoot, "com.example.ui", "class"));
    }

    @Test
    void rejectsNonProjectFolder() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(projectRoot, "com.example.ui", "LoginView"));
    }
}
