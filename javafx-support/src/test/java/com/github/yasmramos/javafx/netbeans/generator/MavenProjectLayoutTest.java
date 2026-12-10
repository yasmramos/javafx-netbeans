package com.github.yasmramos.javafx.netbeans.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void inheritsParentBuildAndBuildHelperRoots() throws Exception {
        Path parent = projectRoot.resolve("parent");
        Path child = projectRoot.resolve("child");
        Files.createDirectories(parent);
        Files.createDirectories(child);
        Files.writeString(parent.resolve("pom.xml"), """
                <project>
                    <properties>
                        <shared.dir>parent-code</shared.dir>
                    </properties>
                    <build>
                        <sourceDirectory>${shared.dir}</sourceDirectory>
                        <resources>
                            <resource>
                                <directory>parent-assets</directory>
                            </resource>
                        </resources>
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
                                                <source>parent-generated</source>
                                            </sources>
                                        </configuration>
                                    </execution>
                                </executions>
                            </plugin>
                        </plugins>
                    </build>
                </project>
                """);
        Files.writeString(child.resolve("pom.xml"), """
                <project>
                    <parent>
                        <groupId>com.example</groupId>
                        <artifactId>parent</artifactId>
                        <version>1</version>
                        <relativePath>../parent/pom.xml</relativePath>
                    </parent>
                    <build>
                        <resources>
                            <resource>
                                <directory>child-assets</directory>
                            </resource>
                        </resources>
                    </build>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(child);

        assertEquals(child.resolve("parent-code"), layout.sourceRoot());
        assertTrue(layout.sourceRoots().contains(child.resolve("parent-generated")));
        assertTrue(layout.resourceRoots().contains(child.resolve("child-assets")));
        assertTrue(layout.resourceRoots().contains(child.resolve("parent-assets")));
    }

    @Test
    void appliesDefaultProfileLayout() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>dev</id>
                            <activation>
                                <activeByDefault>true</activeByDefault>
                            </activation>
                            <build>
                                <sourceDirectory>profile-code</sourceDirectory>
                                <resources>
                                    <resource>
                                        <directory>profile-assets</directory>
                                    </resource>
                                </resources>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("profile-code"), layout.sourceRoot());
        assertTrue(layout.resourceRoots().contains(projectRoot.resolve("profile-assets")));
    }

    @Test
    void appliesProfileActivatedByExistingFile() throws Exception {
        Files.writeString(projectRoot.resolve("profile.marker"), "");
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>file-profile</id>
                            <activation>
                                <file>
                                    <exists>profile.marker</exists>
                                </file>
                            </activation>
                            <build>
                                <sourceDirectory>file-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("file-code"), layout.sourceRoot());
    }

    @Test
    void readsBuildHelperAddedRoots() throws Exception {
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
                                            <goal>add-resource</goal>
                                        </goals>
                                        <configuration>
                                            <sources>
                                                <source>generated/src</source>
                                            </sources>
                                            <resources>
                                                <resource>
                                                    <directory>generated/res</directory>
                                                </resource>
                                            </resources>
                                        </configuration>
                                    </execution>
                                </executions>
                            </plugin>
                        </plugins>
                    </build>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("src/main/java")));
        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("generated/src")));
        assertTrue(layout.resourceRoots().contains(projectRoot.resolve("src/main/resources")));
        assertTrue(layout.resourceRoots().contains(projectRoot.resolve("generated/res")));
    }

    @Test
    void appliesProfileActivatedByProperty() throws Exception {
        System.setProperty("javafx.netbeans.test.profile", "on");
        try {
            Files.writeString(projectRoot.resolve("pom.xml"), """
                    <project>
                        <profiles>
                            <profile>
                                <id>property-profile</id>
                                <activation>
                                    <property>
                                        <name>javafx.netbeans.test.profile</name>
                                        <value>on</value>
                                    </property>
                                </activation>
                                <build>
                                    <sourceDirectory>property-code</sourceDirectory>
                                </build>
                            </profile>
                        </profiles>
                    </project>
                    """);

            MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

            assertEquals(projectRoot.resolve("property-code"), layout.sourceRoot());
        } finally {
            System.clearProperty("javafx.netbeans.test.profile");
        }
    }

    @Test
    void resolvesParentFromLocalRepository() throws Exception {
        Path repository = projectRoot.resolve("repo");
        Path parentPom = repository.resolve("com/example/parent/1/parent-1.pom");
        Files.createDirectories(parentPom.getParent());
        Files.writeString(parentPom, """
                <project>
                    <build>
                        <sourceDirectory>repo-code</sourceDirectory>
                    </build>
                </project>
                """);
        Path child = projectRoot.resolve("child");
        Files.createDirectories(child);
        Files.writeString(child.resolve("pom.xml"), """
                <project>
                    <parent>
                        <groupId>com.example</groupId>
                        <artifactId>parent</artifactId>
                        <version>1</version>
                        <relativePath/>
                    </parent>
                </project>
                """);

        String previous = System.getProperty("maven.repo.local");
        System.setProperty("maven.repo.local", repository.toString());
        try {
            MavenProjectLayout layout = MavenProjectLayout.forProject(child);

            assertEquals(child.resolve("repo-code"), layout.sourceRoot());
        } finally {
            if (previous == null) {
                System.clearProperty("maven.repo.local");
            } else {
                System.setProperty("maven.repo.local", previous);
            }
        }
    }

    @Test
    void appliesProfileActivatedByJdkRange() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>jdk-profile</id>
                            <activation>
                                <jdk>[1,)</jdk>
                            </activation>
                            <build>
                                <sourceDirectory>jdk-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("jdk-code"), layout.sourceRoot());
    }

    @Test
    void appliesExplicitProfileFromMavenConfig() throws Exception {
        Files.createDirectories(projectRoot.resolve(".mvn"));
        Files.writeString(projectRoot.resolve(".mvn/maven.config"), "-Pconfig-profile");
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>config-profile</id>
                            <build>
                                <sourceDirectory>config-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("config-code"), layout.sourceRoot());
    }

    @Test
    void readsRootsFromAnyPlugin() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <build>
                        <plugins>
                            <plugin>
                                <artifactId>custom-codegen-plugin</artifactId>
                                <configuration>
                                    <sources>
                                        <source>plugin-src</source>
                                    </sources>
                                    <sourceDirectory>plugin-direct</sourceDirectory>
                                    <outputDirectory>plugin-output</outputDirectory>
                                    <resources>
                                        <resource>
                                            <directory>plugin-res</directory>
                                        </resource>
                                    </resources>
                                </configuration>
                            </plugin>
                        </plugins>
                    </build>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("plugin-src")));
        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("plugin-direct")));
        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("plugin-output")));
        assertTrue(layout.resourceRoots().contains(projectRoot.resolve("plugin-res")));
    }

    @Test
    void deactivatesDefaultProfileFromMavenConfig() throws Exception {
        Files.createDirectories(projectRoot.resolve(".mvn"));
        Files.writeString(projectRoot.resolve(".mvn/maven.config"), "-P!default-profile");
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>default-profile</id>
                            <activation>
                                <activeByDefault>true</activeByDefault>
                            </activation>
                            <build>
                                <sourceDirectory>default-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("src/main/java"), layout.sourceRoot());
    }

    @Test
    void appliesSettingsActiveProfiles() throws Exception {
        Path settings = projectRoot.resolve("settings.xml");
        Files.writeString(settings, """
                <settings>
                    <activeProfiles>
                        <activeProfile>settings-profile</activeProfile>
                    </activeProfiles>
                </settings>
                """);
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>settings-profile</id>
                            <build>
                                <sourceDirectory>settings-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        String previous = System.getProperty("maven.settings");
        System.setProperty("maven.settings", settings.toString());
        try {
            MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

            assertEquals(projectRoot.resolve("settings-code"), layout.sourceRoot());
        } finally {
            if (previous == null) {
                System.clearProperty("maven.settings");
            } else {
                System.setProperty("maven.settings", previous);
            }
        }
    }

    @Test
    void appliesProfilesXmlActiveProfiles() throws Exception {
        Files.writeString(projectRoot.resolve("profiles.xml"), """
                <profilesXml>
                    <activeProfiles>
                        <activeProfile>nb-profile</activeProfile>
                    </activeProfiles>
                </profilesXml>
                """);
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>nb-profile</id>
                            <build>
                                <sourceDirectory>nb-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("nb-code"), layout.sourceRoot());
    }

    @Test
    void appliesNetBeansActiveConfiguration() throws Exception {
        Files.writeString(projectRoot.resolve("nb-configuration.xml"), """
                <project-shared-configuration>
                    <config-data xmlns="http://www.netbeans.org/ns/maven-config-data/1">
                        <configurations>
                            <configuration id="dev" profiles="nb-config-profile"/>
                        </configurations>
                    </config-data>
                </project-shared-configuration>
                """);
        Path privateDir = projectRoot.resolve("nbproject/private");
        Files.createDirectories(privateDir);
        Files.writeString(privateDir.resolve("private.xml"), """
                <project-private>
                    <config-data xmlns="http://www.netbeans.org/ns/maven-config-data/1">
                        <activated>dev</activated>
                    </config-data>
                </project-private>
                """);
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>nb-config-profile</id>
                            <build>
                                <sourceDirectory>nb-config-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("nb-config-code"), layout.sourceRoot());
    }

    @Test
    void appliesNetBeansActiveProfileFragment() throws Exception {
        Files.writeString(projectRoot.resolve("nb-configuration.xml"), """
                <project-shared-configuration>
                    <profiles activeProfiles="fragment-profile"/>
                </project-shared-configuration>
                """);
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                    <profiles>
                        <profile>
                            <id>fragment-profile</id>
                            <build>
                                <sourceDirectory>fragment-code</sourceDirectory>
                            </build>
                        </profile>
                    </profiles>
                </project>
                """);

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("fragment-code"), layout.sourceRoot());
    }

    @Test
    void discoversGeneratedSourceRoots() throws Exception {
        Path generated = projectRoot.resolve("target/generated-sources/custom");
        Files.createDirectories(generated);
        Files.writeString(projectRoot.resolve("pom.xml"), "<project/>");

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertTrue(layout.sourceRoots().contains(projectRoot.resolve("target/generated-sources")));
        assertTrue(layout.sourceRoots().contains(generated));
    }

    @Test
    void fallsBackToDefaultsForMalformedPom() throws Exception {
        Files.writeString(projectRoot.resolve("pom.xml"), "<project>");

        MavenProjectLayout layout = MavenProjectLayout.forProject(projectRoot);

        assertEquals(projectRoot.resolve("src/main/java"), layout.sourceRoot());
        assertEquals(List.of(projectRoot.resolve("src/main/resources")), layout.resourceRoots());
    }
}
