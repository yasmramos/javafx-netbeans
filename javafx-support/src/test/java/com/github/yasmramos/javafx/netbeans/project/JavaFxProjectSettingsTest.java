package com.github.yasmramos.javafx.netbeans.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaFxProjectSettingsTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTripsSettings() throws IOException {
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "com.example.App", "-Xmx1g", "--name demo", "run", 5006);

        JavaFxProjectSettings.save(tempDir, settings);

        assertEquals(settings, JavaFxProjectSettings.load(tempDir));
    }

    @Test
    void returnsDefaultsWhenFileIsMissing() {
        assertEquals(JavaFxProjectSettings.Settings.defaults(), JavaFxProjectSettings.load(tempDir));
    }

    @Test
    void invalidDebugPortFallsBackToDefault() throws IOException {
        Files.writeString(tempDir.resolve(JavaFxProjectSettings.FILE_NAME), "debugPort=not-a-number\n");

        assertEquals(5005, JavaFxProjectSettings.load(tempDir).debugPort());
    }

    @Test
    void outOfRangeDebugPortIsNormalized() {
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings("", "", "", "", 70000);

        assertEquals(5005, settings.debugPort());
    }

    @Test
    void trimsValues() {
        JavaFxProjectSettings.Settings settings = new JavaFxProjectSettings.Settings(
                "  com.example.App  ", "  -Xmx1g  ", "  --name demo  ", "  run  ", 5005);

        assertEquals("com.example.App", settings.mainClass());
        assertEquals("-Xmx1g", settings.vmArgs());
        assertEquals("--name demo", settings.programArgs());
        assertEquals("run", settings.workingDirectory());
    }
}
