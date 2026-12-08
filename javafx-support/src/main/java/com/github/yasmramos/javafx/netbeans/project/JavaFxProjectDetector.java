package com.github.yasmramos.javafx.netbeans.project;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Detects JavaFX Maven projects and their main class without depending on the
 * Maven or Java project APIs.
 */
public final class JavaFxProjectDetector {

    private static final Pattern MODULE_NAME = Pattern.compile("\\bmodule\\s+([\\w.]+)\\s*\\{");
    private static final Pattern PACKAGE = Pattern.compile("\\bpackage\\s+([\\w.]+)\\s*;");
    private static final Pattern APPLICATION = Pattern.compile(
            "extends\\s+(?:javafx\\.application\\.)?Application\\b");
    private static final Pattern MAIN_METHOD = Pattern.compile("\\bstatic\\s+void\\s+main\\s*\\(");

    private JavaFxProjectDetector() {
    }

    /**
     * Result of inspecting a project directory.
     */
    public record ProjectInfo(boolean javaFx, String mainClass, String moduleName, String javaFxVersion) {

        public ProjectInfo {
            mainClass = mainClass == null ? "" : mainClass.trim();
            moduleName = moduleName == null ? "" : moduleName.trim();
            javaFxVersion = javaFxVersion == null ? "" : javaFxVersion.trim();
        }

        public static ProjectInfo notJavaFx() {
            return new ProjectInfo(false, "", "", "");
        }
    }

    public static boolean isJavaFxProject(Path projectRoot) {
        return inspect(projectRoot).javaFx();
    }

    public static ProjectInfo inspect(Path projectRoot) {
        if (projectRoot == null || !Files.isDirectory(projectRoot)) {
            return ProjectInfo.notJavaFx();
        }

        PomInfo pom = readPom(projectRoot.resolve("pom.xml"));
        if (!pom.javaFx() && !hasJavaFxSources(projectRoot)) {
            return ProjectInfo.notJavaFx();
        }

        String moduleName = pom.moduleName().isBlank() ? moduleName(projectRoot) : pom.moduleName();
        String mainClass = pom.mainClass();
        if (mainClass.isBlank()) {
            String scanned = findMainClass(projectRoot);
            if (!scanned.isBlank()) {
                mainClass = moduleName.isBlank() ? scanned : moduleName + "/" + scanned;
            }
        }
        return new ProjectInfo(true, mainClass, moduleName, pom.javaFxVersion());
    }

    private record PomInfo(boolean javaFx, String mainClass, String moduleName, String javaFxVersion) {
    }

    private static PomInfo readPom(Path pom) {
        if (!Files.isRegularFile(pom)) {
            return new PomInfo(false, "", "", "");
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
            String text = document.getDocumentElement().getTextContent();
            boolean javaFx = text.contains("org.openjfx")
                    || text.contains("javafx-maven-plugin")
                    || text.contains("javafx-controls")
                    || text.contains("javafx-fxml");
            return new PomInfo(javaFx, firstText(document, "mainClass"), "", firstText(document, "javafx.version"));
        } catch (Exception ex) {
            return new PomInfo(false, "", "", "");
        }
    }

    private static String firstText(Document document, String tag) {
        NodeList nodes = document.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    private static boolean hasJavaFxSources(Path projectRoot) {
        Path moduleInfo = projectRoot.resolve("src/main/java/module-info.java");
        return Files.isRegularFile(moduleInfo) && read(moduleInfo).contains("javafx");
    }

    private static String moduleName(Path projectRoot) {
        Path moduleInfo = projectRoot.resolve("src/main/java/module-info.java");
        if (!Files.isRegularFile(moduleInfo)) {
            return "";
        }
        Matcher matcher = MODULE_NAME.matcher(read(moduleInfo));
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String findMainClass(Path projectRoot) {
        Path sourceRoot = projectRoot.resolve("src/main/java");
        if (!Files.isDirectory(sourceRoot)) {
            return "";
        }
        List<String> candidates = new ArrayList<>();
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".java"))
                    .filter(file -> !file.getFileName().toString().equals("module-info.java"))
                    .forEach(file -> {
                        String source = read(file);
                        if (APPLICATION.matcher(source).find() && MAIN_METHOD.matcher(source).find()) {
                            candidates.add(qualifiedName(file, source));
                        }
                    });
        } catch (IOException ex) {
            return "";
        }
        candidates.sort(Comparator.comparing((String name) -> !name.endsWith(".App"))
                .thenComparing(Comparator.naturalOrder()));
        return candidates.isEmpty() ? "" : candidates.get(0);
    }

    private static String qualifiedName(Path file, String source) {
        String simpleName = file.getFileName().toString().replaceFirst("\\.java$", "");
        Matcher matcher = PACKAGE.matcher(source);
        return matcher.find() ? matcher.group(1) + "." + simpleName : simpleName;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return "";
        }
    }
}
