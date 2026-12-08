package com.github.yasmramos.javafx.netbeans.generator;

import java.util.Locale;

/**
 * Default naming rules shared by the wizard and the generator.
 */
public final class Naming {

    public static final String DEFAULT_GROUP_ID = "com.example";
    public static final String DEFAULT_VERSION = "1.0.0-SNAPSHOT";
    public static final String DEFAULT_JAVAFX_VERSION = "21.0.13";

    private Naming() {
    }

    public static String toTitle(String name) {
        String trimmed = name == null ? "" : name.trim();
        return trimmed.isEmpty() ? "JavaFX Application" : trimmed;
    }

    /** Turns {@code LoginView} into {@code Login View} for user facing text. */
    public static String humanize(String value) {
        String text = value == null ? "" : value.trim();
        text = text.replaceAll("([a-z0-9])([A-Z])", "$1 $2");
        text = text.replace('_', ' ').trim();
        return text.isEmpty() ? "JavaFX" : text;
    }

    public static String defaultArtifactId(String projectName) {
        String candidate = projectName == null ? "" : projectName.trim().toLowerCase(Locale.ROOT);
        candidate = candidate.replaceAll("[^a-z0-9._-]+", "-");
        candidate = candidate.replaceAll("-{2,}", "-");
        candidate = candidate.replaceAll("^[-._]+|[-._]+$", "");
        return candidate.isEmpty() ? "javafx-app" : candidate;
    }

    public static String defaultPackage(String projectName) {
        String candidate = projectName == null ? "" : projectName.trim().toLowerCase(Locale.ROOT);
        candidate = candidate.replaceAll("[^a-z0-9]+", "");
        if (candidate.isEmpty()) {
            candidate = "app";
        }
        if (Character.isDigit(candidate.charAt(0))) {
            candidate = "app" + candidate;
        }
        return DEFAULT_GROUP_ID + "." + candidate;
    }
}
