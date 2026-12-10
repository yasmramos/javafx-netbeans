package com.github.yasmramos.javafx.netbeans.generator;

/**
 * Build system used by a generated JavaFX project.
 */
public enum BuildSystem {

    MAVEN("Maven", "Maven project with pom.xml and the JavaFX Maven plugin."),
    ANT("Ant", "NetBeans Ant project with build.xml; JavaFX jars are downloaded on first build.");

    private final String displayName;
    private final String description;

    BuildSystem(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
