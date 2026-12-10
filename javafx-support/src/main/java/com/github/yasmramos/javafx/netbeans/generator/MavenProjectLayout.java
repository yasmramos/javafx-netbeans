package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Resolves the source and resource roots declared by a Maven project.
 */
public final class MavenProjectLayout implements ProjectLayout {

    private static final String DEFAULT_SOURCE = "src/main/java";
    private static final String DEFAULT_RESOURCES = "src/main/resources";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]+)}");

    private final Path projectRoot;
    private final List<Path> sourceRoots;
    private final List<Path> resourceRoots;

    private MavenProjectLayout(Path projectRoot, List<Path> sourceRoots,
            List<Path> resourceRoots) {
        this.projectRoot = projectRoot;
        this.sourceRoots = List.copyOf(sourceRoots);
        this.resourceRoots = List.copyOf(resourceRoots);
    }

    public static MavenProjectLayout forProject(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Path root = projectRoot.toAbsolutePath().normalize();
        MavenPomResolver.ResolvedBuild build = MavenPomResolver.resolve(root);
        Map<String, String> properties = build.properties();

        List<Path> sources = new ArrayList<>();
        addPath(sources, root, build.sourceDirectory(), properties);
        if (sources.isEmpty()) {
            sources.add(root.resolve(DEFAULT_SOURCE).normalize());
        }
        addPaths(sources, root, build.addedSources(), properties);
        addGeneratedSources(sources, root);

        List<Path> resources = new ArrayList<>();
        if (build.resourcesConfigured()) {
            addPaths(resources, root, build.resources(), properties);
        }
        if (resources.isEmpty()) {
            resources.add(root.resolve(DEFAULT_RESOURCES).normalize());
        }
        addPaths(resources, root, build.addedResources(), properties);
        return new MavenProjectLayout(root, sources, resources);
    }

    public Path projectRoot() {
        return projectRoot;
    }

    public Path sourceRoot() {
        return sourceRoots.get(0);
    }

    public List<Path> sourceRoots() {
        return sourceRoots;
    }

    public List<Path> resourceRoots() {
        return resourceRoots;
    }

    /**
     * @return the first existing resource root, or the first configured one
     *         when none exists yet
     */
    public Path resourceRoot() {
        for (Path root : resourceRoots) {
            if (Files.isDirectory(root)) {
                return root;
            }
        }
        return resourceRoots.get(0);
    }

    public Path fxmlFile(String packageName, String className) {
        return resourceRoot().resolve(packagePath(packageName))
                .resolve(className.trim() + ".fxml");
    }

    public Path controllerFile(String packageName, String className) {
        return sourceRoot().resolve(packagePath(packageName))
                .resolve(className.trim() + "Controller.java");
    }

    private static Path packagePath(String packageName) {
        if (packageName == null || packageName.isBlank()) {
            return Path.of("");
        }
        return Path.of(packageName.trim().replace('.', '/'));
    }

    private static void addGeneratedSources(List<Path> roots, Path projectRoot) {
        for (String relative : List.of("target/generated-sources",
                "target/generated-test-sources")) {
            Path generated = projectRoot.resolve(relative).normalize();
            if (!Files.isDirectory(generated)) {
                continue;
            }
            addRoot(roots, generated);
            try (Stream<Path> children = Files.list(generated)) {
                children.filter(Files::isDirectory).forEach(child -> addRoot(roots, child));
            } catch (IOException ex) {
                // Keep the generated root even when its children cannot be listed.
            }
        }
    }

    private static void addRoot(List<Path> roots, Path root) {
        Path normalized = root.toAbsolutePath().normalize();
        if (!roots.contains(normalized)) {
            roots.add(normalized);
        }
    }

    private static void addPaths(List<Path> roots, Path projectRoot, List<String> values,
            Map<String, String> properties) {
        for (String value : values) {
            addPath(roots, projectRoot, value, properties);
        }
    }

    private static void addPath(List<Path> roots, Path projectRoot, String value,
            Map<String, String> properties) {
        Path path = resolvePath(projectRoot, value, properties);
        if (path != null && !roots.contains(path)) {
            roots.add(path);
        }
    }

    private static Path resolvePath(Path root, String value, Map<String, String> properties) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String resolved = resolve(value, properties, root);
        if (resolved.isBlank() || resolved.contains("${")) {
            return null;
        }
        try {
            Path path = Path.of(resolved);
            return (path.isAbsolute() ? path : root.resolve(path)).normalize().toAbsolutePath();
        } catch (InvalidPathException ex) {
            return null;
        }
    }

    private static String resolve(String value, Map<String, String> properties, Path root) {
        String result = value;
        for (int iteration = 0; iteration < 20; iteration++) {
            Matcher matcher = PLACEHOLDER.matcher(result);
            StringBuffer resolved = new StringBuffer();
            boolean replaced = false;
            while (matcher.find()) {
                String key = matcher.group(1);
                String replacement = "project.basedir".equals(key) || "basedir".equals(key)
                        ? root.toString() : properties.get(key);
                if (replacement == null) {
                    replacement = matcher.group(0);
                } else {
                    replaced = true;
                }
                matcher.appendReplacement(resolved, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(resolved);
            String next = resolved.toString();
            if (!replaced || next.equals(result)) {
                return next;
            }
            result = next;
        }
        return result;
    }
}
