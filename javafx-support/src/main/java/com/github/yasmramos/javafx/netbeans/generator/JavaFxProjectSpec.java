package com.github.yasmramos.javafx.netbeans.generator;

import java.util.Objects;

/**
 * Immutable description of a JavaFX project to generate.
 */
public record JavaFxProjectSpec(
        String name,
        String groupId,
        String artifactId,
        String version,
        String packageName,
        int javaVersion,
        String javaFxVersion,
        JavaFxTemplate template,
        boolean modular,
        BuildSystem buildSystem) {

    public JavaFxProjectSpec(String name, String groupId, String artifactId, String version,
            String packageName, int javaVersion, String javaFxVersion, JavaFxTemplate template,
            boolean modular) {
        this(name, groupId, artifactId, version, packageName, javaVersion, javaFxVersion,
                template, modular, BuildSystem.MAVEN);
    }

    public JavaFxProjectSpec {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(artifactId, "artifactId");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(packageName, "packageName");
        Objects.requireNonNull(javaFxVersion, "javaFxVersion");
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(buildSystem, "buildSystem");
    }

    /** Directory name created below the chosen location. */
    public String directoryName() {
        return name.trim();
    }

    /** Human readable title used in the generated README and window title. */
    public String title() {
        return Naming.toTitle(name);
    }

    /** Java module name; the package name is a valid module name as well. */
    public String moduleName() {
        return packageName;
    }

    /** Package expressed as a directory path. */
    public String packagePath() {
        return packageName.replace('.', '/');
    }

    /**
     * Main class argument for the JavaFX Maven plugin. Modular projects use the
     * {@code module/class} form expected by the plugin.
     */
    public String mainClass() {
        String className = packageName + ".App";
        return modular ? packageName + "/" + className : className;
    }

    /** Main class in the form expected by {@code java} and Ant. */
    public String plainMainClass() {
        return packageName + ".App";
    }

    public boolean usesFxml() {
        return template == JavaFxTemplate.FXML;
    }

    public boolean usesMaven() {
        return buildSystem == BuildSystem.MAVEN;
    }

    public boolean usesAnt() {
        return buildSystem == BuildSystem.ANT;
    }
}
