package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Resolves the source and resource roots declared by a Maven project.
 */
public final class MavenProjectLayout {

    private static final String DEFAULT_SOURCE = "src/main/java";
    private static final String DEFAULT_RESOURCES = "src/main/resources";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^}]+)}");

    private final Path projectRoot;
    private final Path sourceRoot;
    private final List<Path> resourceRoots;

    private MavenProjectLayout(Path projectRoot, Path sourceRoot, List<Path> resourceRoots) {
        this.projectRoot = projectRoot;
        this.sourceRoot = sourceRoot;
        this.resourceRoots = List.copyOf(resourceRoots);
    }

    public static MavenProjectLayout forProject(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Path root = projectRoot.toAbsolutePath().normalize();
        PomLayout pom = readPom(root.resolve("pom.xml"));

        Path source = resolvePath(root, pom.sourceDirectory(), pom.properties());
        if (source == null) {
            source = root.resolve(DEFAULT_SOURCE).normalize();
        }

        List<Path> resources = new ArrayList<>();
        for (String directory : pom.resourceDirectories()) {
            Path resource = resolvePath(root, directory, pom.properties());
            if (resource != null) {
                resources.add(resource);
            }
        }
        if (resources.isEmpty()) {
            resources.add(root.resolve(DEFAULT_RESOURCES).normalize());
        }
        return new MavenProjectLayout(root, source, resources);
    }

    public Path projectRoot() {
        return projectRoot;
    }

    public Path sourceRoot() {
        return sourceRoot;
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

    private static PomLayout readPom(Path pom) {
        if (!Files.isRegularFile(pom)) {
            return PomLayout.defaults();
        }
        try (InputStream input = Files.newInputStream(pom)) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            Document document = builder.parse(input);

            Element project = document.getDocumentElement();
            Map<String, String> properties = new HashMap<>();
            Element propertiesElement = child(project, "properties");
            if (propertiesElement != null) {
                for (Node node = propertiesElement.getFirstChild(); node != null;
                        node = node.getNextSibling()) {
                    if (node instanceof Element property) {
                        properties.put(name(property), property.getTextContent().trim());
                    }
                }
            }

            String sourceDirectory = null;
            List<String> resourceDirectories = new ArrayList<>();
            Element build = child(project, "build");
            if (build != null) {
                sourceDirectory = text(child(build, "sourceDirectory"));
                Element resources = child(build, "resources");
                if (resources != null) {
                    for (Node node = resources.getFirstChild(); node != null;
                            node = node.getNextSibling()) {
                        if (node instanceof Element resource && "resource".equals(name(resource))) {
                            String directory = text(child(resource, "directory"));
                            if (directory != null && !directory.isBlank()) {
                                resourceDirectories.add(directory);
                            }
                        }
                    }
                }
            }
            return new PomLayout(properties, sourceDirectory, resourceDirectories);
        } catch (Exception ex) {
            return PomLayout.defaults();
        }
    }

    private static Element child(Element parent, String elementName) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && elementName.equals(name(element))) {
                return element;
            }
        }
        return null;
    }

    private static String name(Element element) {
        String localName = element.getLocalName();
        return localName == null ? element.getTagName() : localName;
    }

    private static String text(Element element) {
        if (element == null) {
            return null;
        }
        String value = element.getTextContent().trim();
        return value.isEmpty() ? null : value;
    }

    private record PomLayout(Map<String, String> properties, String sourceDirectory,
            List<String> resourceDirectories) {

        static PomLayout defaults() {
            return new PomLayout(Map.of(), null, List.of());
        }
    }
}
