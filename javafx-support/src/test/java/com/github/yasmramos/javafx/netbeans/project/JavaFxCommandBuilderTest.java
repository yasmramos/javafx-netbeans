package com.github.yasmramos.javafx.netbeans.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaFxCommandBuilderTest {

    @TempDir
    Path projectRoot;

    @Test
    void runUsesTheJavaFxMavenPlugin() throws IOException {
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "com.example.App", "", "--name demo", "work", 5005);

        JavaFxCommand command = JavaFxCommandBuilder.run(projectRoot, settings,
                "com.example.App", "mvn");

        assertEquals(List.of("mvn", "-B", "-q",
                "-Djavafx.mainClass=com.example.App",
                "-Djavafx.args=--name demo",
                "-Djavafx.workingDirectory=work",
                "javafx:run"), command.arguments());
        assertEquals(projectRoot, command.workingDirectory());
        assertNull(command.temporaryFile());
    }

    @Test
    void debugInjectsJdwpIntoATemporaryPom() throws IOException {
        writePom();
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "", "-Xmx1g", "--name demo", "", 5006);

        JavaFxCommand command = JavaFxCommandBuilder.debug(projectRoot, settings,
                "com.example.demo/com.example.demo.App", "mvn");

        int fileOption = command.arguments().indexOf("-f");
        assertTrue(fileOption >= 0);
        assertEquals(command.temporaryFile().toString(), command.arguments().get(fileOption + 1));
        assertTrue(command.arguments().contains("-Djavafx.mainClass=com.example.demo/com.example.demo.App"));
        assertTrue(command.arguments().contains("-Djavafx.args=--name demo"));
        assertTrue(command.arguments().contains("javafx:run"));

        String pom = Files.readString(command.temporaryFile());
        assertTrue(pom.contains("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5006"));
        assertTrue(pom.contains("<option>-Xmx1g</option>"));
        assertTrue(pom.contains("<mainClass>com.example.App</mainClass>"));
    }

    @Test
    void runWithVmOptionsInjectsThemIntoATemporaryPom() throws IOException {
        writePom();
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "", "-Xmx512m", "", "", 5005);

        JavaFxCommand command = JavaFxCommandBuilder.run(projectRoot, settings,
                "com.example.App", "mvn");

        assertNotNull(command.temporaryFile());
        String pom = Files.readString(command.temporaryFile());
        assertTrue(pom.contains("<option>-Xmx512m</option>"));
        assertFalse(pom.contains("-agentlib:jdwp"));
    }

    @Test
    void debugRequiresAMainClass() {
        assertThrows(IllegalArgumentException.class, () -> JavaFxCommandBuilder.debug(
                projectRoot, JavaFxProjectSettings.Settings.defaults(), "", "mvn"));
    }

    @Test
    void wrapsMavenScriptsWithTheWindowsCommandShell() {
        assertEquals(List.of("cmd.exe", "/c", "mvn", "-B", "-q"),
                JavaFxCommandBuilder.mavenCommand("mvn", true));
        assertEquals(List.of("cmd.exe", "/c", "C:\\tools\\mvn.cmd", "-B", "-q"),
                JavaFxCommandBuilder.mavenCommand("C:\\tools\\mvn.cmd", true));
        assertEquals(List.of("mvn", "-B", "-q"),
                JavaFxCommandBuilder.mavenCommand("mvn", false));
    }

    @Test
    void splitsQuotedVmOptions() {
        assertEquals(List.of("-Xmx1g", "-Dname=hello world", "-Dpath=C:\\temp"),
                JavaFxCommandBuilder.splitVmOptions(
                        "-Xmx1g -Dname=\"hello world\" -Dpath=C:\\\\temp"));
    }

    @Test
    void keepsSingleBackslashesInWindowsPaths() {
        assertEquals(List.of("-Dpath=C:\\temp", "-Ddir=C:\\Program Files"),
                JavaFxCommandBuilder.splitVmOptions(
                        "-Dpath=C:\\temp -Ddir=\"C:\\Program Files\""));
    }

    @Test
    void antRunUsesTheProjectBuildFileAndSettings() throws IOException {
        Files.writeString(projectRoot.resolve("build.xml"),
                "<project><target name=\"run\"/></project>");
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "com.example.App", "-Xmx1g", "--name demo", "", 5006);

        JavaFxCommand command = JavaFxCommandBuilder.antRun(projectRoot, settings,
                "com.example.App", "ant");

        assertEquals(List.of("ant", "-q", "-f",
                projectRoot.resolve("build.xml").toString(),
                "-Dmain.class=com.example.App",
                "-Djavafx.args=--name demo",
                "-Djavafx.working.dir=" + projectRoot,
                "-Djavafx.vmargs=-Xmx1g",
                "run"), command.arguments());
        assertNull(command.temporaryFile());
    }

    @Test
    void antDebugUsesAnExistingDebugTarget() throws IOException {
        Files.writeString(projectRoot.resolve("build.xml"),
                "<project><target name=\"debug\"/></project>");
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "", "-Xmx1g", "--name demo", "", 5006);

        JavaFxCommand command = JavaFxCommandBuilder.antDebug(projectRoot, settings,
                "com.example.App", "ant");

        assertNull(command.temporaryFile());
        assertTrue(command.arguments().contains("-Djavafx.debug.port=5006"));
        assertTrue(command.arguments().contains(
                "-Djavafx.vmargs=-Xmx1g -agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5006"));
        assertEquals("debug", command.arguments().get(command.arguments().size() - 1));
    }

    @Test
    void antDebugAddsATemporaryBuildFileWhenTheTargetIsMissing() throws IOException {
        Files.writeString(projectRoot.resolve("build.xml"),
                "<project><target name=\"run\"/></project>");
        JavaFxProjectSettings.Settings settings = JavaFxProjectSettings.Settings.defaults();

        JavaFxCommand command = JavaFxCommandBuilder.antDebug(projectRoot, settings,
                "com.example.App", "ant");

        assertNotNull(command.temporaryFile());
        String build = Files.readString(command.temporaryFile());
        assertTrue(build.contains("<import file=\"build.xml\"/>"));
        assertTrue(build.contains("<target name=\"debug\""));
        assertTrue(command.arguments().contains("-f"));
        assertTrue(command.arguments().contains(command.temporaryFile().toString()));
    }

    @Test
    void antDebugRequiresAMainClass() {
        assertThrows(IllegalArgumentException.class, () -> JavaFxCommandBuilder.antDebug(
                projectRoot, JavaFxProjectSettings.Settings.defaults(), "", "ant"));
    }

    @Test
    void wrapsAntScriptsWithTheWindowsCommandShell() {
        assertEquals(List.of("cmd.exe", "/c", "ant", "-q"),
                JavaFxCommandBuilder.antCommand("ant", true));
        assertEquals(List.of("cmd.exe", "/c", "C:\\tools\\ant.bat", "-q"),
                JavaFxCommandBuilder.antCommand("C:\\tools\\ant.bat", true));
        assertEquals(List.of("ant", "-q"),
                JavaFxCommandBuilder.antCommand("ant", false));
    }

    private void writePom() throws IOException {
        Files.writeString(projectRoot.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId>
                  <artifactId>demo</artifactId>
                  <version>1</version>
                  <build><plugins><plugin>
                    <groupId>org.openjfx</groupId>
                    <artifactId>javafx-maven-plugin</artifactId>
                    <version>0.0.8</version>
                    <configuration><mainClass>com.example.App</mainClass></configuration>
                  </plugin></plugins></build>
                </project>
                """);
    }
}
