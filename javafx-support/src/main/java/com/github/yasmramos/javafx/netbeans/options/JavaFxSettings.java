package com.github.yasmramos.javafx.netbeans.options;

import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import com.github.yasmramos.javafx.netbeans.generator.JavaFxTemplate;
import com.github.yasmramos.javafx.netbeans.generator.Naming;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.prefs.Preferences;
import org.openide.util.NbPreferences;

/**
 * Persistent defaults used by the New JavaFX Project wizard.
 */
public final class JavaFxSettings {

    private static final String KEY_JAVA_VERSION = "java.version";
    private static final String KEY_JAVAFX_VERSION = "javafx.version";
    private static final String KEY_TEMPLATE = "template";
    private static final String KEY_BUILD_SYSTEM = "build.system";
    private static final String KEY_MODULAR = "modular";
    private static final String KEY_LAST_LOCATION = "last.location";
    private static final String KEY_MAVEN_EXECUTABLE = "maven.executable";
    private static final String KEY_ANT_EXECUTABLE = "ant.executable";

    private JavaFxSettings() {
    }

    private static Preferences preferences() {
        return NbPreferences.forModule(JavaFxSettings.class);
    }

    public static int javaVersion() {
        return preferences().getInt(KEY_JAVA_VERSION, 21);
    }

    public static void setJavaVersion(int value) {
        preferences().putInt(KEY_JAVA_VERSION, value);
    }

    public static String javaFxVersion() {
        return preferences().get(KEY_JAVAFX_VERSION, Naming.DEFAULT_JAVAFX_VERSION);
    }

    public static void setJavaFxVersion(String value) {
        preferences().put(KEY_JAVAFX_VERSION, value == null ? "" : value.trim());
    }

    public static JavaFxTemplate template() {
        String stored = preferences().get(KEY_TEMPLATE, JavaFxTemplate.FXML.name());
        try {
            return JavaFxTemplate.valueOf(stored);
        } catch (IllegalArgumentException ex) {
            return JavaFxTemplate.FXML;
        }
    }

    public static void setTemplate(JavaFxTemplate value) {
        preferences().put(KEY_TEMPLATE, value.name());
    }

    public static BuildSystem buildSystem() {
        String stored = preferences().get(KEY_BUILD_SYSTEM, BuildSystem.MAVEN.name());
        try {
            return BuildSystem.valueOf(stored);
        } catch (IllegalArgumentException ex) {
            return BuildSystem.MAVEN;
        }
    }

    public static void setBuildSystem(BuildSystem value) {
        preferences().put(KEY_BUILD_SYSTEM, value.name());
    }

    public static boolean modular() {
        return preferences().getBoolean(KEY_MODULAR, true);
    }

    public static void setModular(boolean value) {
        preferences().putBoolean(KEY_MODULAR, value);
    }

    public static Path lastLocation() {
        String stored = preferences().get(KEY_LAST_LOCATION, "");
        if (stored.isBlank()) {
            return null;
        }
        try {
            return Path.of(stored);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public static void setLastLocation(Path location) {
        preferences().put(KEY_LAST_LOCATION, location == null ? "" : location.toString());
    }

    public static String mavenExecutable() {
        String value = preferences().get(KEY_MAVEN_EXECUTABLE, "mvn");
        return value == null || value.isBlank() ? "mvn" : value.trim();
    }

    public static void setMavenExecutable(String value) {
        preferences().put(KEY_MAVEN_EXECUTABLE, value == null ? "" : value.trim());
    }

    public static String antExecutable() {
        String value = preferences().get(KEY_ANT_EXECUTABLE, "");
        return value == null || value.isBlank() ? defaultAntExecutable() : value.trim();
    }

    private static String defaultAntExecutable() {
        String home = System.getProperty("netbeans.home");
        String dirs = System.getProperty("netbeans.dirs");
        StringBuilder candidates = new StringBuilder();
        if (home != null) {
            candidates.append(home);
        }
        if (dirs != null) {
            for (String dir : dirs.split(java.io.File.pathSeparator)) {
                if (candidates.length() > 0) {
                    candidates.append(java.io.File.pathSeparator);
                }
                candidates.append(dir);
            }
        }
        for (String dir : candidates.toString().split(java.io.File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            Path base = Path.of(dir, "extide", "ant", "bin");
            for (String name : new String[]{"ant", "ant.bat"}) {
                Path ant = base.resolve(name);
                if (Files.isRegularFile(ant)) {
                    return ant.toString();
                }
            }
        }
        return "ant";
    }

    public static void setAntExecutable(String value) {
        preferences().put(KEY_ANT_EXECUTABLE, value == null ? "" : value.trim());
    }
}
