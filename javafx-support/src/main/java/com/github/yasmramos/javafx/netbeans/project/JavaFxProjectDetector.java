package com.github.yasmramos.javafx.netbeans.project;

import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import com.github.yasmramos.javafx.netbeans.generator.ProjectLayout;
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
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Detects JavaFX Maven and Ant projects and their main class without depending
 * on the Maven or Java project APIs.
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
    public record ProjectInfo(boolean javaFx, String mainClass, String moduleName,
            String javaFxVersion, BuildSystem buildSystem) {

        public ProjectInfo {
            mainClass = mainClass == null ? "" : mainClass.trim();
            moduleName = moduleName == null ? "" : moduleName.trim();
            javaFxVersion = javaFxVersion == null ? "" : javaFxVersion.trim();
            buildSystem = buildSystem == null ? BuildSystem.MAVEN : buildSystem;
        }

        public ProjectInfo(boolean javaFx, String mainClass, String moduleName,
                String javaFxVersion) {
            this(javaFx, mainClass, moduleName, javaFxVersion, BuildSystem.MAVEN);
        }

        public static ProjectInfo notJavaFx() {
            return new ProjectInfo(false, "", "", "", BuildSystem.MAVEN);
        }
    }

    public static boolean isJavaFxProject(Path projectRoot) {
        return inspect(projectRoot).javaFx();
    }

    public static BuildSystem buildSystem(Path projectRoot) {
        if (projectRoot == null) {
            return BuildSystem.MAVEN;
        }
        Path root = projectRoot.toAbsolutePath().normalize();
        if (Files.isRegularFile(root.resolve("pom.xml"))) {
            return BuildSystem.MAVEN;
        }
        return isAntProject(root) ? BuildSystem.ANT : BuildSystem.MAVEN;
    }

    public static ProjectInfo inspect(Path projectRoot) {
        if (projectRoot == null || !Files.isDirectory(projectRoot)) {
            return ProjectInfo.notJavaFx();
        }

        Path root = projectRoot.toAbsolutePath().normalize();
        PomInfo pom = readPom(root.resolve("pom.xml"));
        AntInfo ant = readAnt(root.resolve("build.xml"));
        if (!pom.javaFx() && !ant.javaFx() && !hasJavaFxSources(root)) {
            return ProjectInfo.notJavaFx();
        }

        BuildSystem buildSystem = buildSystem(root);
        String moduleName = pom.moduleName().isBlank() ? moduleName(root) : pom.moduleName();
        String mainClass = pom.mainClass();
        if (mainClass.isBlank() && buildSystem == BuildSystem.ANT) {
            mainClass = ant.mainClass();
        }
        if (mainClass.isBlank()) {
            String scanned = findMainClass(root);
            if (!scanned.isBlank()) {
                mainClass = buildSystem == BuildSystem.MAVEN && !moduleName.isBlank()
                        ? moduleName + "/" + scanned : scanned;
            }
        }
        String javaFxVersion = pom.javaFxVersion();
        if (javaFxVersion.isBlank() && buildSystem == BuildSystem.ANT) {
            javaFxVersion = ant.javaFxVersion();
        }
        return new ProjectInfo(true, mainClass, moduleName, javaFxVersion, buildSystem);
    }

    private record PomInfo(boolean javaFx, String mainClass, String moduleName, String javaFxVersion) {
    }

    private record AntInfo(boolean javaFx, String mainClass, String javaFxVersion) {
    }

    private static PomInfo readPom(Path pom) {
        if (!Files.isRegularFile(pom)) {
            return new PomInfo(false, "", "", "");
        }
        try {
            Document document = parse(pom);
            String text = document.getDocumentElement().getTextContent();
            boolean javaFx = text.contains("org.openjfx")
                    || text.contains("javafx-maven-plugin")
                    || text.contains("javafx-controls")
                    || text.contains("javafx-fxml");
            return new PomInfo(javaFx, firstText(document, "mainClass"), "",
                    firstText(document, "javafx.version"));
        } catch (Exception ex) {
            return new PomInfo(false, "", "", "");
        }
    }

    private static AntInfo readAnt(Path buildXml) {
        if (!Files.isRegularFile(buildXml)) {
            return new AntInfo(false, "", "");
        }
        try {
            Document document = parse(buildXml);
            String text = document.getDocumentElement().getTextContent();
            String mainClass = "";
            String javaFxVersion = "";
            NodeList properties = document.getElementsByTagName("property");
            for (int i = 0; i < properties.getLength(); i++) {
                Element property = (Element) properties.item(i);
                String name = property.getAttribute("name");
                String value = property.getAttribute("value");
                if (value.isBlank()) {
                    value = property.getTextContent();
                }
                if ("main.class".equals(name)) {
                    mainClass = value.trim();
                } else if ("javafx.version".equals(name)) {
                    javaFxVersion = value.trim();
                }
            }
            boolean javaFx = text.contains("org.openjfx")
                    || text.contains("javafx.version")
                    || text.contains("javafx.modules")
                    || text.contains("javafx-controls")
                    || text.contains("javafx-fxml");
            return new AntInfo(javaFx, mainClass, javaFxVersion);
        } catch (Exception ex) {
            return new AntInfo(false, "", "");
        }
    }

    private static Document parse(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler());
        try (InputStream input = Files.newInputStream(file)) {
            return builder.parse(input);
        }
    }

    private static String firstText(Document document, String tag) {
        NodeList nodes = document.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    private static boolean isAntProject(Path projectRoot) {
        return Files.isRegularFile(projectRoot.resolve("build.xml"))
                || Files.isRegularFile(projectRoot.resolve("nbproject/project.xml"));
    }

    private static boolean hasJavaFxSources(Path projectRoot) {
        boolean maven = Files.isRegularFile(projectRoot.resolve("pom.xml"));
        for (Path sourceRoot : ProjectLayout.forProject(projectRoot).sourceRoots()) {
            Path moduleInfo = sourceRoot.resolve("module-info.java");
            if (Files.isRegularFile(moduleInfo) && read(moduleInfo).contains("javafx")) {
                return true;
            }
            if (maven || !Files.isDirectory(sourceRoot)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(sourceRoot)) {
                if (files.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().endsWith(".java"))
                        .filter(file -> !file.getFileName().toString().equals("module-info.java"))
                        .anyMatch(file -> {
                            String source = read(file);
                            return source.contains("javafx.") || APPLICATION.matcher(source).find();
                        })) {
                    return true;
                }
            } catch (IOException ex) {
                // Try the next source root.
            }
        }
        return false;
    }

    private static String moduleName(Path projectRoot) {
        for (Path sourceRoot : ProjectLayout.forProject(projectRoot).sourceRoots()) {
            Path moduleInfo = sourceRoot.resolve("module-info.java");
            if (Files.isRegularFile(moduleInfo)) {
                Matcher matcher = MODULE_NAME.matcher(read(moduleInfo));
                if (matcher.find()) {
                    return matcher.group(1);
                }
            }
        }
        return "";
    }

    private static String findMainClass(Path projectRoot) {
        List<String> candidates = new ArrayList<>();
        for (Path sourceRoot : ProjectLayout.forProject(projectRoot).sourceRoots()) {
            if (!Files.isDirectory(sourceRoot)) {
                continue;
            }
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
                // Try the next source root.
            }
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
