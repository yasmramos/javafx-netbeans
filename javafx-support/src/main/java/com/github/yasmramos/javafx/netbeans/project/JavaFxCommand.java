package com.github.yasmramos.javafx.netbeans.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * A ready-to-run Maven command for a JavaFX project.
 */
public record JavaFxCommand(List<String> arguments, String display, Path workingDirectory,
        Path temporaryPom) {

    public JavaFxCommand(List<String> arguments, String display, Path workingDirectory) {
        this(arguments, display, workingDirectory, null);
    }

    public JavaFxCommand {
        arguments = List.copyOf(arguments);
        display = Objects.requireNonNull(display, "display");
        workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");
    }
}
