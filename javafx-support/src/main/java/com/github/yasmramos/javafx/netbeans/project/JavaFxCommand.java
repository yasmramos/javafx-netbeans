package com.github.yasmramos.javafx.netbeans.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * A ready-to-run build-tool command for a JavaFX project.
 */
public record JavaFxCommand(List<String> arguments, String display, Path workingDirectory,
        Path temporaryFile) {

    public JavaFxCommand(List<String> arguments, String display, Path workingDirectory) {
        this(arguments, display, workingDirectory, null);
    }

    /**
     * @deprecated use {@link #temporaryFile()}; the temporary file can also be
     * an Ant build file.
     */
    @Deprecated
    public Path temporaryPom() {
        return temporaryFile;
    }

    public JavaFxCommand {
        arguments = List.copyOf(arguments);
        display = Objects.requireNonNull(display, "display");
        workingDirectory = Objects.requireNonNull(workingDirectory, "workingDirectory");
    }
}
