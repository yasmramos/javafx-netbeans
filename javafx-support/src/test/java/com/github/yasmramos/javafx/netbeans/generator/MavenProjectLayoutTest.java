package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MavenProjectLayoutTest {

    @TempDir
    Path projectRoot;

    @Test
    void usesStandardLayoutWithoutBuildConfiguration() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), "<project/>");

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("src/main/java"), layout.sourceRoot());
        assertEquals(List.of(projectRoot.resolve("src/main/resources")), layout.resourceRoots());
    }

    @Test
    void readsCustomSourceAndResourceDirectories() throws Exception {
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

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("code"), layout.sourceRoot());
        assertEquals(List.of(projectRoot.resolve("assets")), layout.resourceRoots());
        assertEquals(projectRoot.resolve("assets/com/example/View.fxml"),
                layout.fxmlFile("com.example", "View"));
        assertEquals(projectRoot.resolve("code/com/example/ViewController.java"),
                layout.controllerFile("com.example", "View"));
    }

    @Test
    void resolvesPropertiesAndPrefersExistingResourceRoot() throws Exception {
        Files.createDirectories(projectRoot.resolve("src/main/custom"));
        Files.createDirectories(projectRoot.resolve("src/main/assets"));
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <properties>
                        <src.dir>src/main/custom</src.dir>
                        <asset.dir>src/main/assets</asset.dir>
                    </properties>
                    <build>
                        <sourceDirectory>${project.basedir}/${src.dir}</sourceDirectory>
                        <resources>
                            <resource>
                                <directory>${project.basedir}/missing</directory>
                            </resource>
                            <resource>
                                <directory>${project.basedir}/${asset.dir}</directory>
                            </resource>
                        </resources>
                    </build>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("src/main/custom"), layout.sourceRoot());
        assertEquals(projectRoot.resolve("src/main/assets"), layout.resourceRoot());
        assertEquals(projectRoot.resolve("src/main/assets/com/example/View.fxml"),
                layout.fxmlFile("com.example", "View"));
    }

    @Test
    void fallsBackToDefaultsForMalformedPom() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), "<project>");

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("src/main/java"), layout.sourceRoot());
        assertEquals(List.of(projectRoot.resolve("src/main/resources")), layout.resourceRoots());
    }
}
