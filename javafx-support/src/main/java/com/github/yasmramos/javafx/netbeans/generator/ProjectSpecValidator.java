package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Validates the values entered in the New JavaFX Project wizard.
 */
public final class ProjectSpecValidator {

    private static final Pattern MAVEN_ID =
            Pattern.compile("[A-Za-z0-9_.-]+");
    private static final Pattern VERSION =
            Pattern.compile("[0-9]+(\\.[0-9]+)*(-[A-Za-z0-9_.-]+)?");

    private static final Set<String> WINDOWS_RESERVED = Set.of(
            "con", "prn", "aux", "nul",
            "com1", "com2", "com3", "com4", "com5", "com6", "com7", "com8", "com9",
            "lpt1", "lpt2", "lpt3", "lpt4", "lpt5", "lpt6", "lpt7", "lpt8", "lpt9");

    private ProjectSpecValidator() {
    }

    /**
     * @return an empty list when the specification can be generated, otherwise
     *         one human readable message per problem.
     */
    public static List<String> validate(JavaFxProjectSpec spec, Path location) {
        List<String> errors = new ArrayList<>();

        validateDirectoryName(spec.name(), errors);
        validateMavenId(spec.groupId(), "Group Id", errors);
        validateMavenId(spec.artifactId(), "Artifact Id", errors);
        if (!VERSION.matcher(spec.version().trim()).matches()) {
            errors.add("Version must look like 1.0.0 or 1.0.0-SNAPSHOT.");
        }
        validatePackage(spec.packageName(), errors);
        if (spec.javaVersion() < 17) {
            errors.add("Java version must be 17 or newer.");
        }
        if (!VERSION.matcher(spec.javaFxVersion().trim()).matches()) {
            errors.add("JavaFX version must look like 21.0.13.");
        }
        validateTarget(spec, location, errors);

        return errors;
    }

    private static void validateDirectoryName(String name, List<String> errors) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            errors.add("Project name is required.");
            return;
        }
        if (value.equals(".") || value.equals("..")) {
            errors.add("Project name cannot be '.' or '..'.");
        }
        if (value.chars().anyMatch(c -> c == '/' || c == '\\' || c == ':' || c == '*'
                || c == '?' || c == '"' || c == '<' || c == '>' || c == '|')) {
            errors.add("Project name contains characters that are not valid in a folder name.");
        }
        if (value.endsWith(".") || value.endsWith(" ")) {
            errors.add("Project name cannot end with a dot or a space.");
        }
        if (WINDOWS_RESERVED.contains(value.toLowerCase(Locale.ROOT))) {
            errors.add("Project name is reserved on Windows.");
        }
    }

    private static void validateMavenId(String value, String label, List<String> errors) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            errors.add(label + " is required.");
            return;
        }
        if (!MAVEN_ID.matcher(trimmed).matches()) {
            errors.add(label + " may only contain letters, digits, '.', '_' and '-'.");
        }
    }

    private static void validatePackage(String packageName, List<String> errors) {
        String value = packageName == null ? "" : packageName.trim();
        if (value.isEmpty()) {
            errors.add("Package is required.");
            return;
        }
        String[] segments = value.split("\\.", -1);
        for (String segment : segments) {
            if (!JavaNames.isValidIdentifier(segment)) {
                if (JavaNames.isJavaKeyword(segment)) {
                    errors.add("Package segment '" + segment + "' is a Java keyword.");
                } else {
                    errors.add("Package segment '" + segment + "' is not a valid Java identifier.");
                }
                return;
            }
        }
    }

    private static void validateTarget(JavaFxProjectSpec spec, Path location, List<String> errors) {
        if (location == null) {
            errors.add("Location is required.");
            return;
        }
        Path target = location.resolve(spec.directoryName());
        if (Files.exists(target)) {
            if (!Files.isDirectory(target)) {
                errors.add("A file named '" + target.getFileName() + "' already exists.");
            } else if (!isEmptyDirectory(target)) {
                errors.add("Directory '" + target + "' already exists and is not empty.");
            }
        }
        if (Files.exists(location) && !Files.isDirectory(location)) {
            errors.add("Location must be a directory.");
        }
        Path parent = Files.exists(location) ? location : location.getParent();
        if (parent != null && Files.exists(parent) && !Files.isWritable(parent)) {
            errors.add("Location is not writable.");
        }
    }

    private static boolean isEmptyDirectory(Path directory) {
        try (Stream<Path> entries = Files.list(directory)) {
            return entries.findAny().isEmpty();
        } catch (IOException ex) {
            return false;
        }
    }
}
