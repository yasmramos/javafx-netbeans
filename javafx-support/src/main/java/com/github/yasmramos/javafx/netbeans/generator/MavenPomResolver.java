package com.github.yasmramos.javafx.netbeans.generator;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Resolves the effective build configuration of a Maven project, including
 * parent POMs, active profiles and build-helper roots.
 */
final class MavenPomResolver {

    private static final Pattern VERSION_SEPARATOR = Pattern.compile("[^0-9]+");

    private MavenPomResolver() {
    }

    record ResolvedBuild(String sourceDirectory, List<String> resources,
            boolean resourcesConfigured, List<String> addedSources,
            List<String> addedResources, Map<String, String> properties) {

        ResolvedBuild {
            resources = List.copyOf(resources);
            addedSources = List.copyOf(addedSources);
            addedResources = List.copyOf(addedResources);
            properties = Map.copyOf(properties);
        }

        static ResolvedBuild empty() {
            return new ResolvedBuild(null, List.of(), false, List.of(), List.of(), Map.of());
        }

        BuildModel build() {
            return new BuildModel(sourceDirectory, resources, resourcesConfigured,
                    addedSources, addedResources);
        }
    }

    static ResolvedBuild resolve(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Path root = projectRoot.toAbsolutePath().normalize();
        Set<String> activeProfiles = new LinkedHashSet<>();
        Set<String> inactiveProfiles = new HashSet<>();
        readMavenConfig(root, activeProfiles, inactiveProfiles);
        readNetBeansProfiles(root, activeProfiles);
        readSettingsProfiles(activeProfiles);
        return effective(root.resolve("pom.xml"), activeProfiles, inactiveProfiles, new HashSet<>());
    }

    private static void readMavenConfig(Path root, Set<String> activeProfiles,
            Set<String> inactiveProfiles) {
        Path config = findMavenConfig(root);
        if (config != null) {
            try {
                parseProfileArguments(Files.readString(config).split("\\s+"),
                        activeProfiles, inactiveProfiles);
            } catch (IOException ex) {
                // Ignore an unreadable maven.config and keep the POM activation rules.
            }
        }
        String mavenArgs = System.getenv("MAVEN_ARGS");
        if (mavenArgs != null) {
            parseProfileArguments(mavenArgs.split("\\s+"), activeProfiles, inactiveProfiles);
        }
    }

    private static Path findMavenConfig(Path root) {
        for (Path current = root; current != null; current = current.getParent()) {
            Path config = current.resolve(".mvn/maven.config");
            if (Files.isRegularFile(config)) {
                return config;
            }
        }
        return null;
    }

    private static void parseProfileArguments(String[] arguments, Set<String> activeProfiles,
            Set<String> inactiveProfiles) {
        for (int index = 0; index < arguments.length; index++) {
            String argument = arguments[index].trim();
            if (argument.isEmpty() || argument.startsWith("#")) {
                continue;
            }
            String profiles = null;
            if ("-P".equals(argument) || "--activate-profiles".equals(argument)) {
                if (index + 1 < arguments.length) {
                    profiles = arguments[++index];
                }
            } else if (argument.startsWith("--activate-profiles=")) {
                profiles = argument.substring("--activate-profiles=".length());
            } else if (argument.startsWith("-P") && argument.length() > 2) {
                profiles = argument.substring(2);
            }
            if (profiles == null) {
                continue;
            }
            for (String profile : profiles.split(",")) {
                String id = profile.trim();
                if (id.isEmpty()) {
                    continue;
                }
                if (id.startsWith("!")) {
                    inactiveProfiles.add(id.substring(1));
                } else {
                    activeProfiles.add(id);
                }
            }
        }
    }

    private static void readNetBeansProfiles(Path root, Set<String> activeProfiles) {
        readProfilesXml(root.resolve("profiles.xml"), activeProfiles);

        Map<String, List<String>> configurations = new LinkedHashMap<>();
        Path shared = root.resolve("nb-configuration.xml");
        Path privateXml = root.resolve("nbproject/private/private.xml");
        readNetBeansConfigurations(shared, configurations);
        readNetBeansConfigurations(privateXml, configurations);
        readActiveProfilesFragment(shared, activeProfiles);
        readActiveProfilesFragment(privateXml, activeProfiles);

        String active = activated(privateXml);
        if (active == null) {
            active = activated(shared);
        }
        if (active == null || active.isBlank()) {
            return;
        }
        List<String> profiles = configurations.get(active);
        if (profiles != null) {
            activeProfiles.addAll(profiles);
        } else if (!"default".equals(active)) {
            activeProfiles.add(active);
        }
    }

    private static void readProfilesXml(Path profilesXml, Set<String> activeProfiles) {
        if (!Files.isRegularFile(profilesXml)) {
            return;
        }
        try (InputStream input = Files.newInputStream(profilesXml)) {
            Element active = child(parse(input).getDocumentElement(), "activeProfiles");
            for (Element profile : children(active, "activeProfile")) {
                String id = text(profile);
                if (id != null) {
                    activeProfiles.add(id);
                }
            }
        } catch (Exception ex) {
            // Ignore an unreadable profiles.xml; POM activation rules still apply.
        }
    }

    private static void readNetBeansConfigurations(Path file,
            Map<String, List<String>> configurations) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (InputStream input = Files.newInputStream(file)) {
            for (Element configuration : descendants(parse(input).getDocumentElement(),
                    "configuration")) {
                String id = configuration.getAttribute("id");
                if (!id.isBlank()) {
                    configurations.put(id, splitProfiles(configuration.getAttribute("profiles")));
                }
            }
        } catch (Exception ex) {
            // Ignore unreadable NetBeans configuration; POM activation rules still apply.
        }
    }

    private static void readActiveProfilesFragment(Path file, Set<String> activeProfiles) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (InputStream input = Files.newInputStream(file)) {
            for (Element profiles : descendants(parse(input).getDocumentElement(), "profiles")) {
                activeProfiles.addAll(splitProfiles(profiles.getAttribute("activeProfiles")));
            }
        } catch (Exception ex) {
            // Ignore unreadable NetBeans profiles; POM activation rules still apply.
        }
    }

    private static List<String> splitProfiles(String profiles) {
        List<String> result = new ArrayList<>();
        if (profiles == null) {
            return result;
        }
        for (String profile : profiles.split("[\\s,]+")) {
            if (!profile.isBlank()) {
                result.add(profile.trim());
            }
        }
        return result;
    }

    private static String activated(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (InputStream input = Files.newInputStream(file)) {
            List<Element> elements = descendants(parse(input).getDocumentElement(), "activated");
            return elements.isEmpty() ? null : text(elements.get(0));
        } catch (Exception ex) {
            return null;
        }
    }

    private static List<Element> descendants(Element parent, String name) {
        List<Element> result = new ArrayList<>();
        if (parent == null) {
            return result;
        }
        if (name.equals(name(parent))) {
            result.add(parent);
        }
        for (Element element : children(parent)) {
            result.addAll(descendants(element, name));
        }
        return result;
    }

    private static void readSettingsProfiles(Set<String> activeProfiles) {
        String settingsPath = System.getProperty("maven.settings");
        String home = System.getProperty("user.home");
        Path settings = settingsPath != null ? Path.of(settingsPath)
                : home == null ? null : Path.of(home, ".m2", "settings.xml");
        if (settings == null || !Files.isRegularFile(settings)) {
            return;
        }
        try (InputStream input = Files.newInputStream(settings)) {
            Element active = child(parse(input).getDocumentElement(), "activeProfiles");
            for (Element profile : children(active, "activeProfile")) {
                String id = text(profile);
                if (id != null) {
                    activeProfiles.add(id);
                }
            }
        } catch (Exception ex) {
            // Ignore unreadable settings; POM activation rules still apply.
        }
    }

    private static ResolvedBuild effective(Path pom, Set<String> activeProfiles,
            Set<String> inactiveProfiles, Set<Path> visited) {
        Path key = pom.toAbsolutePath().normalize();
        if (!visited.add(key) || !Files.isRegularFile(key)) {
            return ResolvedBuild.empty();
        }
        PomModel model = readPom(key);
        ResolvedBuild parent = model.parent() == null ? ResolvedBuild.empty()
                : effective(model.parent().pomFile(), activeProfiles, inactiveProfiles, visited);

        Map<String, String> properties = new LinkedHashMap<>(parent.properties());
        properties.putAll(model.properties());
        BuildModel build = merge(parent.build(), model.build());
        for (ProfileModel profile : activeProfiles(model.profiles(), properties,
                activeProfiles, inactiveProfiles)) {
            properties.putAll(profile.properties());
            build = apply(build, profile.build());
        }
        return new ResolvedBuild(build.sourceDirectory(), build.resources(),
                build.resourcesConfigured(), build.addedSources(), build.addedResources(), properties);
    }

    private static BuildModel merge(BuildModel parent, BuildModel child) {
        String source = child.sourceDirectory() != null
                ? child.sourceDirectory() : parent.sourceDirectory();
        List<String> resources = child.resourcesConfigured()
                ? concat(child.resources(), parent.resources()) : parent.resources();
        boolean resourcesConfigured = child.resourcesConfigured() || parent.resourcesConfigured();
        return new BuildModel(source, resources, resourcesConfigured,
                concat(parent.addedSources(), child.addedSources()),
                concat(parent.addedResources(), child.addedResources()));
    }

    private static BuildModel apply(BuildModel base, BuildModel profile) {
        String source = profile.sourceDirectory() != null
                ? profile.sourceDirectory() : base.sourceDirectory();
        List<String> resources = base.resources();
        boolean resourcesConfigured = base.resourcesConfigured();
        if (profile.resourcesConfigured()) {
            resources = concat(resources, profile.resources());
            resourcesConfigured = true;
        }
        return new BuildModel(source, resources, resourcesConfigured,
                concat(base.addedSources(), profile.addedSources()),
                concat(base.addedResources(), profile.addedResources()));
    }

    private static List<String> concat(List<String> first, List<String> second) {
        if (second.isEmpty()) {
            return first;
        }
        List<String> result = new ArrayList<>(first);
        result.addAll(second);
        return result;
    }

    private static List<ProfileModel> activeProfiles(List<ProfileModel> profiles,
            Map<String, String> properties, Set<String> explicitProfiles,
            Set<String> inactiveProfiles) {
        List<ProfileModel> defaults = new ArrayList<>();
        List<ProfileModel> active = new ArrayList<>();
        for (ProfileModel profile : profiles) {
            String id = profile.id();
            if (id != null && inactiveProfiles.contains(id)) {
                continue;
            }
            if (id != null && explicitProfiles.contains(id)) {
                active.add(profile);
                continue;
            }
            Activation activation = profile.activation();
            if (activation == null) {
                continue;
            }
            if (activation.activeByDefault()) {
                defaults.add(profile);
            } else if (isActive(profile, properties)) {
                active.add(profile);
            }
        }
        if (active.isEmpty()) {
            active.addAll(defaults);
        }
        return active;
    }

    private static boolean isActive(ProfileModel profile, Map<String, String> properties) {
        Activation activation = profile.activation();
        boolean condition = false;
        if (activation.property() != null) {
            condition = true;
            if (!matchesProperty(activation.property(), properties)) {
                return false;
            }
        }
        if (activation.file() != null) {
            condition = true;
            if (!matchesFile(profile.baseDir(), activation.file())) {
                return false;
            }
        }
        if (activation.jdk() != null) {
            condition = true;
            if (!matchesVersion(System.getProperty("java.version", ""), activation.jdk())) {
                return false;
            }
        }
        if (activation.os() != null) {
            condition = true;
            if (!matchesOs(activation.os())) {
                return false;
            }
        }
        return condition;
    }

    private static boolean matchesProperty(PropertyActivation property, Map<String, String> properties) {
        boolean negated = property.name().startsWith("!");
        String name = negated ? property.name().substring(1) : property.name();
        String actual = System.getProperty(name);
        if (actual == null) {
            actual = properties.get(name);
        }
        if (negated) {
            return actual == null;
        }
        if (actual == null) {
            return false;
        }
        return property.value() == null || property.value().isBlank()
                || actual.equals(property.value());
    }

    private static boolean matchesFile(Path baseDir, FileActivation file) {
        if (file.exists() != null) {
            Path path = resolve(baseDir, file.exists());
            return path != null && Files.exists(path);
        }
        if (file.missing() != null) {
            Path path = resolve(baseDir, file.missing());
            return path != null && Files.notExists(path);
        }
        return false;
    }

    private static boolean matchesVersion(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        boolean negated = expected.startsWith("!");
        if (negated) {
            return !matchesVersion(actual, expected.substring(1));
        }
        String range = expected.trim();
        if (range.startsWith("[") || range.startsWith("(")) {
            int comma = range.indexOf(',');
            if (comma < 0 || !(range.endsWith("]") || range.endsWith(")"))) {
                return false;
            }
            String min = range.substring(1, comma).trim();
            String max = range.substring(comma + 1, range.length() - 1).trim();
            boolean minInclusive = range.charAt(0) == '[';
            boolean maxInclusive = range.charAt(range.length() - 1) == ']';
            int minComparison = min.isEmpty() ? 1 : compareVersions(actual, min);
            int maxComparison = max.isEmpty() ? -1 : compareVersions(actual, max);
            if (!min.isEmpty() && (minInclusive ? minComparison < 0 : minComparison <= 0)) {
                return false;
            }
            return max.isEmpty() || (maxInclusive ? maxComparison <= 0 : maxComparison < 0);
        }
        return normalizeVersion(actual).startsWith(normalizeVersion(range));
    }

    private static int compareVersions(String left, String right) {
        String[] leftParts = VERSION_SEPARATOR.split(normalizeVersion(left));
        String[] rightParts = VERSION_SEPARATOR.split(normalizeVersion(right));
        int length = Math.max(leftParts.length, rightParts.length);
        for (int index = 0; index < length; index++) {
            int leftPart = index < leftParts.length ? number(leftParts[index]) : 0;
            int rightPart = index < rightParts.length ? number(rightParts[index]) : 0;
            if (leftPart != rightPart) {
                return Integer.compare(leftPart, rightPart);
            }
        }
        return 0;
    }

    private static int number(String value) {
        try {
            return value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String normalizeVersion(String version) {
        return version.trim().replaceAll("[^0-9.]", ".");
    }

    private static boolean matchesOs(OsActivation os) {
        String name = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String version = System.getProperty("os.version", "").toLowerCase(Locale.ROOT);
        String family = name.contains("windows") ? "windows"
                : name.contains("mac") || name.contains("darwin") ? "mac"
                : name.contains("linux") || name.contains("unix") ? "unix" : "";
        return matchesOsValue(os.name(), name) && matchesOsValue(os.arch(), arch)
                && matchesOsValue(os.version(), version) && matchesOsValue(os.family(), family);
    }

    private static boolean matchesOsValue(String expected, String actual) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        boolean negated = expected.startsWith("!");
        String value = (negated ? expected.substring(1) : expected).toLowerCase(Locale.ROOT);
        boolean match = actual.equals(value) || actual.contains(value);
        return negated ? !match : match;
    }

    private static Path resolve(Path baseDir, String value) {
        try {
            Path path = Path.of(value);
            return (path.isAbsolute() ? path : baseDir.resolve(path)).normalize();
        } catch (InvalidPathException ex) {
            return null;
        }
    }

    private static PomModel readPom(Path pom) {
        Path baseDir = pom.getParent();
        try (InputStream input = Files.newInputStream(pom)) {
            Document document = parse(input);

            Element project = document.getDocumentElement();
            Map<String, String> properties = properties(child(project, "properties"));
            BuildModel build = build(child(project, "build"));
            List<ProfileModel> profiles = profiles(child(project, "profiles"), baseDir);
            Parent parent = parent(child(project, "parent"), baseDir);
            return new PomModel(properties, build, profiles, parent);
        } catch (Exception ex) {
            return new PomModel(Map.of(), BuildModel.empty(), List.of(), null);
        }
    }

    private static Document parse(InputStream input) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler());
        return builder.parse(input);
    }

    private static Parent parent(Element parent, Path baseDir) {
        if (parent == null) {
            return null;
        }
        Element relativeElement = child(parent, "relativePath");
        String relative = relativeElement == null ? "../pom.xml" : text(relativeElement);
        Path pom = null;
        if (relative != null && !relative.isBlank()) {
            Path candidate = baseDir.resolve(relative).normalize();
            if (Files.isDirectory(candidate)) {
                candidate = candidate.resolve("pom.xml");
            }
            if (Files.isRegularFile(candidate)) {
                pom = candidate;
            }
        }
        if (pom == null) {
            pom = repositoryPom(parent);
        }
        return pom == null ? null : new Parent(pom);
    }

    private static Path repositoryPom(Element parent) {
        String groupId = text(child(parent, "groupId"));
        String artifactId = text(child(parent, "artifactId"));
        String version = text(child(parent, "version"));
        if (groupId == null || artifactId == null || version == null) {
            return null;
        }
        String localRepository = System.getProperty("maven.repo.local");
        Path repository = localRepository == null
                ? Path.of(System.getProperty("user.home"), ".m2", "repository")
                : Path.of(localRepository);
        Path pom = repository.resolve(groupId.replace('.', '/'))
                .resolve(artifactId)
                .resolve(version)
                .resolve(artifactId + "-" + version + ".pom");
        return Files.isRegularFile(pom) ? pom : null;
    }

    private static BuildModel build(Element build) {
        if (build == null) {
            return BuildModel.empty();
        }
        Element resourcesElement = child(build, "resources");
        PluginRoots pluginRoots = plugins(child(build, "plugins"));
        return new BuildModel(text(child(build, "sourceDirectory")),
                resourceDirectories(resourcesElement), resourcesElement != null,
                pluginRoots.sources(), pluginRoots.resources());
    }

    private static PluginRoots plugins(Element plugins) {
        List<String> sources = new ArrayList<>();
        List<String> resources = new ArrayList<>();
        for (Element plugin : children(plugins, "plugin")) {
            String artifactId = text(child(plugin, "artifactId"));
            Element configuration = child(plugin, "configuration");
            if (configuration != null) {
                collectRoots(configuration, artifactId, sources, resources);
            }
            for (Element execution : children(child(plugin, "executions"), "execution")) {
                collectRoots(child(execution, "configuration"), artifactId, sources, resources);
            }
        }
        return new PluginRoots(List.copyOf(sources), List.copyOf(resources));
    }

    private static void collectRoots(Element configuration, String artifactId,
            List<String> sources, List<String> resources) {
        if (configuration == null) {
            return;
        }
        sources.addAll(sources(configuration));
        sources.addAll(sourceDirectories(configuration, artifactId));
        resources.addAll(resourceDirectories(child(configuration, "resources")));
        String resourceDirectory = text(child(configuration, "resourceDirectory"));
        if (resourceDirectory != null && !resourceDirectory.isBlank()) {
            resources.add(resourceDirectory);
        }
    }

    private static List<String> sources(Element configuration) {
        return texts(child(configuration, "sources"), "source");
    }

    private static List<String> sourceDirectories(Element configuration, String artifactId) {
        List<String> directories = new ArrayList<>();
        addText(directories, child(configuration, "sourceDirectory"));
        addText(directories, child(configuration, "sourceRoot"));
        addText(directories, child(configuration, "generatedSourcesDirectory"));
        if (isCodegenPlugin(artifactId)) {
            addText(directories, child(configuration, "output"));
            addText(directories, child(configuration, "outputDirectory"));
        }
        for (Element source : children(child(configuration, "sourceDirectories"),
                "sourceDirectory")) {
            addText(directories, source);
        }
        return directories;
    }

    private static boolean isCodegenPlugin(String artifactId) {
        if (artifactId == null) {
            return false;
        }
        String id = artifactId.toLowerCase(Locale.ROOT);
        return id.contains("codegen") || id.contains("generate") || id.contains("generator")
                || id.contains("jaxb") || id.contains("protobuf") || id.contains("avro")
                || id.contains("jsonschema") || id.contains("antlr") || id.contains("openapi")
                || id.contains("swagger") || id.contains("thrift") || id.contains("grpc");
    }

    private static void addText(List<String> values, Element element) {
        String text = text(element);
        if (text != null && !text.isBlank()) {
            values.add(text);
        }
    }

    private static List<String> resourceDirectories(Element resources) {
        List<String> directories = new ArrayList<>();
        for (Element resource : children(resources, "resource")) {
            String directory = text(child(resource, "directory"));
            if (directory != null && !directory.isBlank()) {
                directories.add(directory);
            }
        }
        return directories;
    }

    private static List<ProfileModel> profiles(Element profiles, Path baseDir) {
        List<ProfileModel> result = new ArrayList<>();
        for (Element profile : children(profiles, "profile")) {
            String id = text(child(profile, "id"));
            result.add(new ProfileModel(id, baseDir, activation(child(profile, "activation")),
                    properties(child(profile, "properties")), build(child(profile, "build"))));
        }
        return result;
    }

    private static Activation activation(Element activation) {
        if (activation == null) {
            return null;
        }
        return new Activation(Boolean.parseBoolean(text(child(activation, "activeByDefault"))),
                property(child(activation, "property")), file(child(activation, "file")),
                text(child(activation, "jdk")), os(child(activation, "os")));
    }

    private static PropertyActivation property(Element property) {
        String name = text(child(property, "name"));
        return name == null ? null
                : new PropertyActivation(name, text(child(property, "value")));
    }

    private static FileActivation file(Element file) {
        if (file == null) {
            return null;
        }
        String exists = text(child(file, "exists"));
        String missing = text(child(file, "missing"));
        return exists == null && missing == null ? null : new FileActivation(exists, missing);
    }

    private static OsActivation os(Element os) {
        if (os == null) {
            return null;
        }
        return new OsActivation(text(child(os, "name")), text(child(os, "family")),
                text(child(os, "arch")), text(child(os, "version")));
    }

    private static Map<String, String> properties(Element properties) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Element property : children(properties)) {
            result.put(name(property), property.getTextContent().trim());
        }
        return result;
    }

    private static List<String> texts(Element parent, String name) {
        List<String> result = new ArrayList<>();
        for (Element element : children(parent, name)) {
            String text = text(element);
            if (text != null && !text.isBlank()) {
                result.add(text);
            }
        }
        return result;
    }

    private static List<Element> children(Element parent) {
        List<Element> result = new ArrayList<>();
        if (parent == null) {
            return result;
        }
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                result.add(element);
            }
        }
        return result;
    }

    private static List<Element> children(Element parent, String name) {
        List<Element> result = new ArrayList<>();
        for (Element element : children(parent)) {
            if (name.equals(name(element))) {
                result.add(element);
            }
        }
        return result;
    }

    private static Element child(Element parent, String name) {
        for (Element element : children(parent)) {
            if (name.equals(name(element))) {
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

    private record PomModel(Map<String, String> properties, BuildModel build,
            List<ProfileModel> profiles, Parent parent) {
    }

    private record BuildModel(String sourceDirectory, List<String> resources,
            boolean resourcesConfigured, List<String> addedSources, List<String> addedResources) {

        BuildModel {
            resources = List.copyOf(resources);
            addedSources = List.copyOf(addedSources);
            addedResources = List.copyOf(addedResources);
        }

        static BuildModel empty() {
            return new BuildModel(null, List.of(), false, List.of(), List.of());
        }
    }

    private record ProfileModel(String id, Path baseDir, Activation activation,
            Map<String, String> properties, BuildModel build) {
    }

    private record Activation(boolean activeByDefault, PropertyActivation property,
            FileActivation file, String jdk, OsActivation os) {
    }

    private record PropertyActivation(String name, String value) {
    }

    private record FileActivation(String exists, String missing) {
    }

    private record OsActivation(String name, String family, String arch, String version) {
    }

    private record Parent(Path pomFile) {
    }

    private record PluginRoots(List<String> sources, List<String> resources) {
    }
}
