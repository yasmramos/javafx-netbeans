package com.github.yasmramos.javafx.netbeans.generator;

/**
 * Project layouts offered by the New JavaFX Project wizard.
 */
public enum JavaFxTemplate {

    BASIC("Basic application", "A single Application class that builds its scene in Java code."),
    FXML("FXML application", "An FXML view, a controller and a stylesheet.");

    private final String displayName;
    private final String description;

    JavaFxTemplate(String displayName, String description) {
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
