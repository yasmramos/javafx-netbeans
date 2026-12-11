package com.github.yasmramos.javafx.netbeans.project;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Builds the Maven and Ant commands used to run and debug JavaFX applications.
 *
 * <p>For Maven, VM options are injected into a temporary POM so the JavaFX
 * plugin keeps control of the module path and the platform launcher. For Ant,
 * the generated build file accepts the same options as properties.</p>
 */
public final class JavaFxCommandBuilder {

    private JavaFxCommandBuilder() {
    }

    public static JavaFxCommand run(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String mavenExecutable) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(settings, "settings");
        if (!settings.vmArgs().isBlank()) {
            return withOptions(projectRoot, settings, mainClass, mavenExecutable, false);
        }
        List<String> arguments = maven(mavenExecutable);
        addProperty(arguments, "javafx.mainClass", mainClass);
        addProperty(arguments, "javafx.args", settings.programArgs());
        addProperty(arguments, "javafx.workingDirectory", settings.workingDirectory());
        arguments.add("javafx:run");
        return new JavaFxCommand(arguments, mavenExecutable + " javafx:run", projectRoot);
    }

    public static JavaFxCommand debug(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String mavenExecutable) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(settings, "settings");
        if (mainClass == null || mainClass.isBlank()) {
            throw new IllegalArgumentException("A main class is required for debugging.");
        }
        return withOptions(projectRoot, settings, mainClass, mavenExecutable, true);
    }

    public static JavaFxCommand antRun(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String antExecutable) throws IOException {
        return ant(projectRoot, settings, mainClass, antExecutable, false);
    }

    public static JavaFxCommand antDebug(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String antExecutable) throws IOException {
        if (mainClass == null || mainClass.isBlank()) {
            throw new IllegalArgumentException("A main class is required for debugging.");
        }
        return ant(projectRoot, settings, mainClass, antExecutable, true);
    }

    private static JavaFxCommand ant(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String antExecutable, boolean debug) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(settings, "settings");
        Path buildFile = projectRoot.resolve("build.xml");
        if (!Files.isRegularFile(buildFile)) {
            throw new IOException("build.xml was not found in " + projectRoot);
        }

        Path temporaryBuild = null;
        Path antFile = buildFile;
        if (debug && !hasTarget(buildFile, "debug")) {
            temporaryBuild = writeTemporaryAntBuild(projectRoot);
            antFile = temporaryBuild;
        }

        List<String> arguments = antCommand(antExecutable, isWindows());
        arguments.add("-f");
        arguments.add(antFile.toString());
        addProperty(arguments, "main.class", mainClass);
        addAntProperty(arguments, "javafx.args", settings.programArgs());
        addAntProperty(arguments, "javafx.working.dir",
                antWorkingDirectory(projectRoot, settings.workingDirectory()));
        String vmArgs = settings.vmArgs();
        if (debug) {
            String jdwp = "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:"
                    + settings.debugPort();
            vmArgs = vmArgs.isBlank() ? jdwp : vmArgs + " " + jdwp;
            addAntProperty(arguments, "javafx.debug.port", Integer.toString(settings.debugPort()));
        }
        addAntProperty(arguments, "javafx.vmargs", vmArgs);
        String goal = debug ? "debug" : "run";
        arguments.add(goal);
        return new JavaFxCommand(arguments, antExecutable + " " + goal, projectRoot, temporaryBuild);
    }

    private static String antWorkingDirectory(Path projectRoot, String value) {
        return value == null || value.isBlank() ? projectRoot.toString() : value.trim();
    }

    private static Path writeTemporaryAntBuild(Path projectRoot) throws IOException {
        String content = """
                <?xml version="1.0" encoding="UTF-8"?>
                <project name="javafx-debug" default="debug" basedir=".">
                    <import file="build.xml"/>
                    <target name="debug" depends="compile">
                        <java classname="${main.class}" fork="true" failonerror="true"
                              dir="${javafx.working.dir}">
                            <jvmarg line="--module-path ${javafx.lib} --add-modules ${javafx.modules}"/>
                            <jvmarg line="${javafx.vmargs}"/>
                            <arg line="${javafx.args}"/>
                            <classpath>
                                <pathelement location="${classes.dir}"/>
                            </classpath>
                        </java>
                    </target>
                </project>
                """;
        Path temporary = Files.createTempFile(projectRoot, ".javafx-ant-", ".xml");
        try {
            Files.writeString(temporary, content, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            Files.deleteIfExists(temporary);
            throw ex;
        }
        return temporary;
    }

    private static boolean hasTarget(Path buildFile, String targetName) {
        try {
            Document document = parse(buildFile);
            NodeList targets = document.getElementsByTagName("target");
            for (int i = 0; i < targets.getLength(); i++) {
                if (targetName.equals(((Element) targets.item(i)).getAttribute("name"))) {
                    return true;
                }
            }
        } catch (IOException ex) {
            // The Ant invocation will report the real problem.
        }
        return false;
    }

    private static JavaFxCommand withOptions(Path projectRoot, JavaFxProjectSettings.Settings settings,
            String mainClass, String mavenExecutable, boolean debug) throws IOException {
        Path temporaryPom = writeTemporaryPom(projectRoot, settings, debug);
        List<String> arguments = maven(mavenExecutable);
        arguments.add("-f");
        arguments.add(temporaryPom.toString());
        addProperty(arguments, "javafx.mainClass", mainClass);
        addProperty(arguments, "javafx.args", settings.programArgs());
        addProperty(arguments, "javafx.workingDirectory", settings.workingDirectory());
        arguments.add("javafx:run");
        String goal = debug ? "debug" : "run";
        return new JavaFxCommand(arguments, mavenExecutable + " javafx:run (" + goal + ")",
                projectRoot, temporaryPom);
    }

    private static Path writeTemporaryPom(Path projectRoot, JavaFxProjectSettings.Settings settings,
            boolean debug) throws IOException {
        Path original = projectRoot.resolve("pom.xml");
        if (!Files.isRegularFile(original)) {
            throw new IOException("pom.xml was not found in " + projectRoot);
        }
        Document document = parse(original);
        Element plugin = findJavaFxPlugin(document);
        if (plugin == null) {
            throw new IOException("javafx-maven-plugin is not configured in pom.xml");
        }
        Element configuration = childElement(plugin, "configuration");
        if (configuration == null) {
            configuration = document.createElement("configuration");
            plugin.appendChild(configuration);
        }
        Element options = childElement(configuration, "options");
        if (options == null) {
            options = document.createElement("options");
            configuration.appendChild(options);
        }
        if (debug) {
            addOption(document, options, "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:"
                    + settings.debugPort());
        }
        for (String option : splitVmOptions(settings.vmArgs())) {
            addOption(document, options, option);
        }
        Path temporary = Files.createTempFile(projectRoot, ".javafx-pom-", ".xml");
        try {
            write(document, temporary);
        } catch (IOException ex) {
            Files.deleteIfExists(temporary);
            throw ex;
        }
        return temporary;
    }

    private static Document parse(Path pom) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            return builder.parse(pom.toFile());
        } catch (Exception ex) {
            throw new IOException("Could not read " + pom, ex);
        }
    }

    private static void write(Document document, Path file) throws IOException {
        try {
            TransformerFactory factory = TransformerFactory.newInstance();
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            Transformer transformer = factory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(document), new StreamResult(file.toFile()));
        } catch (Exception ex) {
            throw new IOException("Could not write " + file, ex);
        }
    }

    private static Element findJavaFxPlugin(Document document) {
        Element managed = null;
        NodeList plugins = document.getElementsByTagName("plugin");
        for (int i = 0; i < plugins.getLength(); i++) {
            Element plugin = (Element) plugins.item(i);
            if (!"javafx-maven-plugin".equals(childText(plugin, "artifactId"))) {
                continue;
            }
            if (isUnderPluginManagement(plugin)) {
                if (managed == null) {
                    managed = plugin;
                }
            } else {
                return plugin;
            }
        }
        return managed;
    }

    private static boolean isUnderPluginManagement(Element plugin) {
        Node parent = plugin.getParentNode();
        while (parent != null) {
            if (parent.getNodeType() == Node.ELEMENT_NODE
                    && "pluginManagement".equals(parent.getNodeName())) {
                return true;
            }
            parent = parent.getParentNode();
        }
        return false;
    }

    private static Element childElement(Element parent, String name) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE && name.equals(child.getNodeName())) {
                return (Element) child;
            }
        }
        return null;
    }

    private static String childText(Element parent, String name) {
        Element child = childElement(parent, name);
        return child == null ? "" : child.getTextContent().trim();
    }

    private static void addOption(Document document, Element options, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        Element option = document.createElement("option");
        option.setTextContent(value);
        options.appendChild(option);
    }

    static List<String> splitVmOptions(String value) {
        List<String> options = new ArrayList<>();
        if (value == null) {
            return options;
        }
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (escaped) {
                current.append(character);
                escaped = false;
            } else if (character == '\\') {
                char next = i + 1 < value.length() ? value.charAt(i + 1) : 0;
                boolean escapable = quote != 0
                        ? next == quote || next == '\\'
                        : next == '\\' || next == '"' || next == '\'' || Character.isWhitespace(next);
                if (escapable) {
                    escaped = true;
                } else {
                    current.append(character);
                }
            } else if (quote != 0) {
                if (character == quote) {
                    quote = 0;
                } else {
                    current.append(character);
                }
            } else if (character == '"' || character == '\'') {
                quote = character;
            } else if (Character.isWhitespace(character)) {
                if (current.length() > 0) {
                    options.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(character);
            }
        }
        if (escaped) {
            current.append('\\');
        }
        if (current.length() > 0) {
            options.add(current.toString());
        }
        return options;
    }

    private static List<String> maven(String mavenExecutable) {
        return mavenCommand(mavenExecutable, isWindows());
    }

    static List<String> mavenCommand(String mavenExecutable, boolean windows) {
        List<String> arguments = new ArrayList<>();
        if (windows && !mavenExecutable.toLowerCase(Locale.ROOT).endsWith(".exe")) {
            arguments.add("cmd.exe");
            arguments.add("/c");
        }
        arguments.add(mavenExecutable);
        arguments.add("-B");
        arguments.add("-q");
        return arguments;
    }

    static List<String> antCommand(String antExecutable, boolean windows) {
        List<String> arguments = new ArrayList<>();
        String lower = antExecutable.toLowerCase(Locale.ROOT);
        if (windows && !lower.endsWith(".exe")) {
            arguments.add("cmd.exe");
            arguments.add("/c");
        }
        arguments.add(antExecutable);
        arguments.add("-q");
        return arguments;
    }

    private static void addAntProperty(List<String> arguments, String name, String value) {
        arguments.add("-D" + name + "=" + (value == null ? "" : value.trim()));
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static void addProperty(List<String> arguments, String name, String value) {
        if (value != null && !value.isBlank()) {
            arguments.add("-D" + name + "=" + value.trim());
        }
    }
}
