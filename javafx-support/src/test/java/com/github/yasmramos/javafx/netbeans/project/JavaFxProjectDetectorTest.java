package com.github.yasmramos.javafx.netbeans.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaFxProjectDetectorTest {

    @TempDir
    Path tempDir;

    @Test
    void detectsJavaFxMavenProjectAndMainClass() throws IOException {
        Path root = project("""
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId>
                  <artifactId>demo</artifactId>
                  <version>1</version>
                  <properties><javafx.version>21.0.13</javafx.version></properties>
                  <dependencies>
                    <dependency>
                      <groupId>org.openjfx</groupId>
                      <artifactId>javafx-controls</artifactId>
                      <version>${javafx.version}</version>
                    </dependency>
                  </dependencies>
                  <build><plugins><plugin>
                    <groupId>org.openjfx</groupId>
                    <artifactId>javafx-maven-plugin</artifactId>
                    <version>0.0.8</version>
                    <configuration><mainClass>com.example.demo.App</mainClass></configuration>
                  </plugin></plugins></build>
                </project>
                """);

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(root);

        assertTrue(info.javaFx());
        assertEquals("com.example.demo.App", info.mainClass());
        assertEquals("21.0.13", info.javaFxVersion());
    }

    @Test
    void detectsModularMainClassFromModuleInfo() throws IOException {
        Path root = project("""
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId>
                  <artifactId>demo</artifactId>
                  <version>1</version>
                  <dependencies>
                    <dependency>
                      <groupId>org.openjfx</groupId>
                      <artifactId>javafx-controls</artifactId>
                      <version>21.0.13</version>
                    </dependency>
                  </dependencies>
                </project>
                """);
        write(root.resolve("src/main/java/module-info.java"),
                "module com.example.demo { requires javafx.controls; }");
        write(root.resolve("src/main/java/com/example/demo/App.java"), """
                package com.example.demo;

                import javafx.application.Application;

                public class App extends Application {
                    public static void main(String[] args) {
                        launch(args);
                    }
                }
                """);

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(root);

        assertTrue(info.javaFx());
        assertEquals("com.example.demo", info.moduleName());
        assertEquals("com.example.demo/com.example.demo.App", info.mainClass());
    }

    @Test
    void detectsJavaFxAntProjectAndMainClass() throws IOException {
        Path root = Files.createDirectories(tempDir.resolve("ant-demo"));
        write(root.resolve("build.xml"), """
                <project name="demo">
                    <property name="javafx.version" value="21.0.13"/>
                    <property name="main.class" value="com.example.demo.App"/>
                </project>
                """);
        write(root.resolve("src/com/example/demo/App.java"), """
                package com.example.demo;

                import javafx.application.Application;

                public class App extends Application {
                    public static void main(String[] args) {
                        launch(args);
                    }
                }
                """);

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(root);

        assertTrue(info.javaFx());
        assertEquals(BuildSystem.ANT, info.buildSystem());
        assertEquals("com.example.demo.App", info.mainClass());
        assertEquals("21.0.13", info.javaFxVersion());
    }

    @Test
    void keepsAntModularMainClassWithoutModulePrefix() throws IOException {
        Path root = Files.createDirectories(tempDir.resolve("ant-modular"));
        write(root.resolve("build.xml"), "<project name=\"demo\"/>");
        write(root.resolve("src/module-info.java"), "module com.example.demo { requires javafx.controls; }");
        write(root.resolve("src/com/example/demo/App.java"), """
                package com.example.demo;

                import javafx.application.Application;

                public class App extends Application {
                    public static void main(String[] args) {
                        launch(args);
                    }
                }
                """);

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(root);

        assertEquals(BuildSystem.ANT, info.buildSystem());
        assertEquals("com.example.demo", info.moduleName());
        assertEquals("com.example.demo.App", info.mainClass());
    }

    @Test
    void detectsAntMainClassFromSourceWhenBuildFileHasNoProperty() throws IOException {
        Path root = Files.createDirectories(tempDir.resolve("ant-scan"));
        write(root.resolve("build.xml"), "<project name=\"demo\"><target name=\"run\"/></project>");
        write(root.resolve("src/com/example/demo/App.java"), """
                package com.example.demo;

                import javafx.application.Application;

                public class App extends Application {
                    public static void main(String[] args) {
                        launch(args);
                    }
                }
                """);

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(root);

        assertTrue(info.javaFx());
        assertEquals(BuildSystem.ANT, info.buildSystem());
        assertEquals("com.example.demo.App", info.mainClass());
    }

    @Test
    void rejectsPlainMavenProject() throws IOException {
        Path root = project("""
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId>
                  <artifactId>plain</artifactId>
                  <version>1</version>
                  <dependencies>
                    <dependency>
                      <groupId>org.junit.jupiter</groupId>
                      <artifactId>junit-jupiter</artifactId>
                      <version>5.10.0</version>
                    </dependency>
                  </dependencies>
                </project>
                """);

        assertFalse(JavaFxProjectDetector.isJavaFxProject(root));
    }

    @Test
    void ignoresMalformedPom() throws IOException {
        Path root = project("<project><broken>");

        assertFalse(JavaFxProjectDetector.isJavaFxProject(root));
    }

    private Path project(String pom) throws IOException {
        Path root = Files.createDirectories(tempDir.resolve("demo"));
        write(root.resolve("pom.xml"), pom);
        return root;
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
