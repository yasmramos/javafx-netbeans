package com.github.yasmramos.javafx.netbeans.project;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Per-project settings stored in {@code .javafx.properties}.
 */
public final class JavaFxProjectSettings {

    public static final String FILE_NAME = ".javafx.properties";

    private static final String MAIN_CLASS = "mainClass";
    private static final String VM_ARGS = "vmArgs";
    private static final String PROGRAM_ARGS = "programArgs";
    private static final String WORKING_DIRECTORY = "workingDirectory";
    private static final String DEBUG_PORT = "debugPort";
    private static final int DEFAULT_DEBUG_PORT = 5005;

    private JavaFxProjectSettings() {
    }

    public record Settings(String mainClass, String vmArgs, String programArgs,
            String workingDirectory, int debugPort) {

        public Settings {
            mainClass = trim(mainClass);
            vmArgs = trim(vmArgs);
            programArgs = trim(programArgs);
            workingDirectory = trim(workingDirectory);
            debugPort = debugPort >= 1 && debugPort <= 65535 ? debugPort : DEFAULT_DEBUG_PORT;
        }

        public static Settings defaults() {
            return new Settings("", "", "", "", DEFAULT_DEBUG_PORT);
        }
    }

    public static Path file(Path projectRoot) {
        return Objects.requireNonNull(projectRoot, "projectRoot").resolve(FILE_NAME);
    }

    public static Settings load(Path projectRoot) {
        Path file = file(projectRoot);
        if (!Files.isRegularFile(file)) {
            return Settings.defaults();
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        } catch (IOException ex) {
            return Settings.defaults();
        }
        return new Settings(
                properties.getProperty(MAIN_CLASS, ""),
                properties.getProperty(VM_ARGS, ""),
                properties.getProperty(PROGRAM_ARGS, ""),
                properties.getProperty(WORKING_DIRECTORY, ""),
                parsePort(properties.getProperty(DEBUG_PORT, "")));
    }

    public static void save(Path projectRoot, Settings settings) throws IOException {
        Objects.requireNonNull(settings, "settings");
        Properties properties = new Properties();
        properties.setProperty(MAIN_CLASS, settings.mainClass());
        properties.setProperty(VM_ARGS, settings.vmArgs());
        properties.setProperty(PROGRAM_ARGS, settings.programArgs());
        properties.setProperty(WORKING_DIRECTORY, settings.workingDirectory());
        properties.setProperty(DEBUG_PORT, Integer.toString(settings.debugPort()));
        Path file = file(projectRoot);
        Files.createDirectories(file.getParent());
        try (OutputStream output = Files.newOutputStream(file)) {
            properties.store(output, "JavaFX project settings");
        }
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value.trim());
            return port >= 1 && port <= 65535 ? port : DEFAULT_DEBUG_PORT;
        } catch (NumberFormatException ex) {
            return DEFAULT_DEBUG_PORT;
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
