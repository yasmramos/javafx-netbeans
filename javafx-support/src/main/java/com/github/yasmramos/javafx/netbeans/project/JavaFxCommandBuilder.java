package com.github.yasmramos.javafx.netbeans.project;

import java.io.IOException;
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
 * Builds the Maven commands used to run and debug JavaFX applications.
 *
 * <p>VM options are injected into a temporary POM so the JavaFX Maven plugin
 * keeps control of the module path and the platform launcher.</p>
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

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static void addProperty(List<String> arguments, String name, String value) {
        if (value != null && !value.isBlank()) {
            arguments.add("-D" + name + "=" + value.trim());
        }
    }
}
