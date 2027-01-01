package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Class loader used to read the FXML document of a project.
 *
 * <p>JavaFX always comes from the kit: a project pins its own JavaFX version,
 * and mixing it with the kit's runtime fails with {@code LinkageError} because
 * the same {@code Node} hierarchy ends up backed by two different classes.
 * Everything else is resolved from the project first, so custom controls and
 * their dependencies keep working.</p>
 */
final class ProjectClassLoader extends ClassLoader {

    private static final List<String> PLATFORM_PREFIXES = List.of(
            "javafx.", "com.sun.javafx.", "com.sun.glass.", "com.sun.prism.",
            "com.sun.scenario.", "com.sun.webkit.", "netscape.javascript.");

    private final ClassLoader project;
    private final ClassLoader platform;

    ProjectClassLoader(ClassLoader project, ClassLoader platform) {
        super(platform);
        this.project = project;
        this.platform = platform;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (platform == null || isPlatformClass(name)) {
            return super.loadClass(name, resolve);
        }
        synchronized (getClassLoadingLock(name)) {
            Class<?> type = findLoadedClass(name);
            if (type == null) {
                try {
                    type = project.loadClass(name);
                } catch (ClassNotFoundException ex) {
                    type = super.loadClass(name, false);
                }
            }
            if (resolve) {
                resolveClass(type);
            }
            return type;
        }
    }

    @Override
    public URL getResource(String name) {
        URL url = project.getResource(name);
        return url != null ? url : super.getResource(name);
    }

    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
        List<URL> urls = new ArrayList<>(Collections.list(project.getResources(name)));
        urls.addAll(Collections.list(super.getResources(name)));
        return Collections.enumeration(urls);
    }

    @Override
    public String toString() {
        return "designer project class loader (" + project + ")";
    }

    private static boolean isPlatformClass(String name) {
        for (String prefix : PLATFORM_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
