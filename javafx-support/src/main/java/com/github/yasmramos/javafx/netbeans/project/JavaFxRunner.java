package com.github.yasmramos.javafx.netbeans.project;

import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import com.github.yasmramos.javafx.netbeans.options.JavaFxSettings;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.openide.util.NbBundle;
import org.openide.windows.IOProvider;
import org.openide.windows.InputOutput;
import org.openide.windows.OutputWriter;

/**
 * Starts and stops JavaFX applications and forwards their output to the
 * NetBeans Output window.
 */
public final class JavaFxRunner {

    public enum Mode {
        RUN,
        DEBUG
    }

    private static final String OUTPUT_NAME = "JavaFX";
    private static final Map<Path, Running> RUNNING = new ConcurrentHashMap<>();

    private JavaFxRunner() {
    }

    private record Running(Process process, Path temporaryFile) {
    }

    public static void run(Path projectRoot, Mode mode) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(mode, "mode");
        if (isRunning(projectRoot)) {
            throw new IllegalStateException(NbBundle.getMessage(JavaFxRunner.class, "ERR_AlreadyRunning"));
        }

        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(projectRoot);
        if (!info.javaFx()) {
            throw new IllegalArgumentException(NbBundle.getMessage(JavaFxRunner.class, "ERR_NotJavaFx"));
        }

        JavaFxProjectSettings.Settings settings = JavaFxProjectSettings.load(projectRoot);
        String mainClass = settings.mainClass().isBlank() ? info.mainClass() : settings.mainClass();
        if (mode == Mode.DEBUG && mainClass.isBlank()) {
            throw new IllegalArgumentException(NbBundle.getMessage(JavaFxRunner.class, "ERR_MainClassMissing"));
        }

        JavaFxCommand command;
        if (info.buildSystem() == BuildSystem.ANT) {
            String antMainClass = plainMainClass(mainClass);
            command = mode == Mode.DEBUG
                    ? JavaFxCommandBuilder.antDebug(projectRoot, settings, antMainClass,
                            JavaFxSettings.antExecutable())
                    : JavaFxCommandBuilder.antRun(projectRoot, settings, antMainClass,
                            JavaFxSettings.antExecutable());
        } else {
            command = mode == Mode.DEBUG
                    ? JavaFxCommandBuilder.debug(projectRoot, settings, mainClass,
                            JavaFxSettings.mavenExecutable())
                    : JavaFxCommandBuilder.run(projectRoot, settings, mainClass,
                            JavaFxSettings.mavenExecutable());
        }

        InputOutput io = IOProvider.getDefault().getIO(OUTPUT_NAME, false);
        OutputWriter output = io.getOut();

        Process process;
        try {
            process = new ProcessBuilder(command.arguments())
                    .directory(projectRoot.toFile())
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException ex) {
            delete(command.temporaryFile());
            throw ex;
        }

        Running running = new Running(process, command.temporaryFile());
        Running previous = RUNNING.putIfAbsent(projectRoot, running);
        if (previous != null && !previous.process().isAlive()) {
            RUNNING.remove(projectRoot, previous);
            previous = RUNNING.putIfAbsent(projectRoot, running);
        }
        if (previous != null) {
            terminate(process);
            delete(command.temporaryFile());
            throw new IllegalStateException(NbBundle.getMessage(JavaFxRunner.class, "ERR_AlreadyRunning"));
        }

        SwingUtilities.invokeLater(io::select);
        output.println("> " + command.display());
        output.flush();

        Thread pump = new Thread(() -> pump(process, io, projectRoot, running),
                "JavaFX: " + projectRoot.getFileName());
        pump.setDaemon(true);
        pump.start();
    }

    public static boolean isRunning(Path projectRoot) {
        Running running = RUNNING.get(projectRoot);
        if (running == null) {
            return false;
        }
        if (!running.process().isAlive()) {
            RUNNING.remove(projectRoot, running);
            delete(running.temporaryFile());
            return false;
        }
        return true;
    }

    public static void stop(Path projectRoot) {
        Running running = RUNNING.remove(projectRoot);
        if (running == null) {
            return;
        }
        Process process = running.process();
        try {
            List<ProcessHandle> descendants = process.descendants().toList();
            descendants.forEach(ProcessHandle::destroy);
            process.destroy();
            try {
                if (!process.waitFor(3, TimeUnit.SECONDS)) {
                    descendants.forEach(ProcessHandle::destroyForcibly);
                    process.destroyForcibly();
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        } finally {
            delete(running.temporaryFile());
        }
    }

    private static void pump(Process process, InputOutput io, Path projectRoot, Running running) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            OutputWriter output = io.getOut();
            String line;
            while ((line = reader.readLine()) != null) {
                output.println(line);
                output.flush();
            }
            int exitCode = process.waitFor();
            output.println("[JavaFX process exited with code " + exitCode + "]");
            output.flush();
        } catch (IOException ex) {
            // The Output window may have been closed by the user.
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            RUNNING.remove(projectRoot, running);
            delete(running.temporaryFile());
        }
    }

    private static void terminate(Process process) {
        process.descendants().forEach(ProcessHandle::destroy);
        process.destroy();
    }

    private static String plainMainClass(String mainClass) {
        int slash = mainClass == null ? -1 : mainClass.indexOf('/');
        return slash >= 0 ? mainClass.substring(slash + 1) : mainClass;
    }

    private static void delete(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            // Best effort cleanup of the temporary build file.
        }
    }
}
