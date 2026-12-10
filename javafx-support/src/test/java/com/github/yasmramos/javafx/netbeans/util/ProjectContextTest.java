package com.github.yasmramos.javafx.netbeans.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.LocalFileSystem;

class ProjectContextTest {

    @TempDir
    Path projectRoot;

    @Test
    void detectsPackageFromCustomSourceRoot() throws Exception {
        Files.createDirectories(projectRoot.resolve("code/com/example/ui"));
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

        FileObject folder = fileObject("code/com/example/ui");

        assertEquals(projectRoot.toAbsolutePath().normalize(),
                ProjectContext.projectRoot(folder));
        assertEquals("com.example.ui", ProjectContext.packageName(folder));
    }

    @Test
    void detectsPackageFromCustomResourceRoot() throws Exception {
        Files.createDirectories(projectRoot.resolve("code"));
        Files.createDirectories(projectRoot.resolve("assets/com/example/ui"));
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

        FileObject folder = fileObject("assets/com/example/ui");

        assertEquals("com.example.ui", ProjectContext.packageName(folder));
    }

    @Test
    void detectsPackageFromBuildHelperSourceRoot() throws Exception {
        Files.createDirectories(projectRoot.resolve("generated/com/example/ui"));
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <build>
                        <plugins>
                            <plugin>
                                <artifactId>build-helper-maven-plugin</artifactId>
                                <executions>
                                    <execution>
                                        <goals>
                                            <goal>add-source</goal>
                                        </goals>
                                        <configuration>
                                            <sources>
                                                <source>generated</source>
                                            </sources>
                                        </configuration>
                                    </execution>
                                </executions>
                            </plugin>
                        </plugins>
                    </build>
                </project>
                """);

        FileObject folder = fileObject("generated/com/example/ui");

        assertEquals("com.example.ui", ProjectContext.packageName(folder));
    }

    @Test
    void detectsPackageFromAntSourceRoot() throws Exception {
        Files.createDirectories(projectRoot.resolve("src/com/example/ui"));
        Files.createDirectories(projectRoot.resolve("resources"));
        Files.writeString(projectRoot.resolve("build.xml"), "<project/>");

        FileObject folder = fileObject("src/com/example/ui");

        assertEquals(projectRoot.toAbsolutePath().normalize(),
                ProjectContext.projectRoot(folder));
        assertEquals("com.example.ui", ProjectContext.packageName(folder));
    }

    private FileObject fileObject(String path) throws Exception {
        LocalFileSystem filesystem = new LocalFileSystem();
        filesystem.setRootDirectory(projectRoot.toFile());
        FileObject folder = filesystem.findResource(path);
        assertNotNull(folder);
        return folder;
    }
}
