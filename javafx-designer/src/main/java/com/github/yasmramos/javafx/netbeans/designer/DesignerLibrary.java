package com.github.yasmramos.javafx.netbeans.designer;

import com.oracle.javafx.scenebuilder.kit.library.BuiltinLibrary;
import com.oracle.javafx.scenebuilder.kit.library.Library;
import com.oracle.javafx.scenebuilder.kit.library.LibraryItem;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import javafx.scene.Node;
import org.netbeans.api.java.classpath.ClassPath;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/**
 * Scene Builder library that combines the built-in controls with the public
 * controls compiled by the project that owns the FXML file.
 */
final class DesignerLibrary extends Library {

    static final String CUSTOM_SECTION = "Custom";

    private static final Logger LOG = Logger.getLogger(DesignerLibrary.class.getName());

    private static final List<String> PLATFORM_PACKAGE_PREFIXES = List.of(
            "java.", "javax.", "jdk.", "sun.", "com.sun.", "javafx.",
            "com.oracle.javafx.", "org.openjfx.", "org.glassfish.",
            "org.netbeans.", "org.openide.");

    private final Comparator<String> sectionComparator =
            BuiltinLibrary.getLibrary().getSectionComparator();

    private DesignerLibrary(ClassLoader classLoader, List<Path> roots) {
        setClassLoader(classLoader);
        List<LibraryItem> items = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (LibraryItem item : BuiltinLibrary.getLibrary().getItems()) {
            items.add(new LibraryItem(item.getName(), item.getSection(), item.getFxmlText(),
                    item.getIconURL(), this));
            names.add(item.getName());
        }
        for (Path root : roots) {
            addProjectItems(root, classLoader, items, names);
        }
        getItems().setAll(items);
    }

    static Library forFile(FileObject fileObject) {
        if (fileObject == null) {
            return BuiltinLibrary.getLibrary();
        }
        ClassPath classPath = ClassPath.getClassPath(fileObject, ClassPath.EXECUTE);
        if (classPath == null) {
            LOG.log(Level.INFO, "No project classpath for {0}", fileObject);
            return BuiltinLibrary.getLibrary();
        }
        return forClassPath(classPath);
    }

    static Library forClassPath(ClassPath classPath) {
        ClassLoader classLoader = classPath.getClassLoader(true);
        if (classLoader == null) {
            return BuiltinLibrary.getLibrary();
        }
        List<Path> roots = outputRoots(classPath);
        DesignerLibrary library = new DesignerLibrary(classLoader, roots);
        LOG.log(Level.FINE, "Designer library: {0} items from {1} roots ({2})",
                new Object[]{library.getItems().size(), roots.size(), classLoader});
        return library;
    }

    static Library forRoots(ClassLoader classLoader, List<Path> roots) {
        return new DesignerLibrary(classLoader, roots);
    }

    private static List<Path> outputRoots(ClassPath classPath) {
        Set<Path> roots = new LinkedHashSet<>();
        for (FileObject root : classPath.getRoots()) {
            File file = FileUtil.toFile(root);
            if (file == null) {
                FileObject archive = FileUtil.getArchiveFile(root);
                file = archive == null ? null : FileUtil.toFile(archive);
            }
            if (file != null && (file.isDirectory() || isJar(file))) {
                roots.add(file.toPath());
            }
        }
        return new ArrayList<>(roots);
    }

    private static boolean isJar(File file) {
        return file.isFile() && file.getName().endsWith(".jar");
    }

    private void addProjectItems(Path root, ClassLoader classLoader, List<LibraryItem> items,
            Set<String> names) {
        if (Files.isDirectory(root)) {
            scanDirectory(root, classLoader, items, names);
        } else if (isJar(root.toFile())) {
            scanJar(root, classLoader, items, names);
        }
    }

    private void scanDirectory(Path root, ClassLoader classLoader, List<LibraryItem> items,
            Set<String> names) {
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".class"))
                    .forEach(file -> addProjectClass(className(root, file), classLoader, items, names));
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot scan project classes in " + root, ex);
        }
    }

    private void scanJar(Path jar, ClassLoader classLoader, List<LibraryItem> items,
            Set<String> names) {
        try (JarFile archive = new JarFile(jar.toFile(), false)) {
            archive.stream()
                    .map(JarEntry::getName)
                    .filter(name -> name.endsWith(".class"))
                    .filter(name -> !name.startsWith("META-INF/"))
                    .map(name -> name.substring(0, name.length() - ".class".length())
                            .replace('/', '.'))
                    .forEach(className -> addProjectClass(className, classLoader, items, names));
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot scan project jar " + jar, ex);
        }
    }

    private static String className(Path root, Path file) {
        String relative = root.relativize(file).toString()
                .replace('/', '.').replace('\\', '.');
        return relative.substring(0, relative.length() - ".class".length());
    }

    private void addProjectClass(String className, ClassLoader classLoader, List<LibraryItem> items,
            Set<String> names) {
        if (className.contains("$") || "module-info".equals(className)
                || isPlatformClass(className)) {
            return;
        }
        try {
            Class<?> type = Class.forName(className, false, classLoader);
            if (!isInsertableControl(type) || !names.add(type.getSimpleName())) {
                return;
            }
            items.add(new LibraryItem(type.getSimpleName(), CUSTOM_SECTION,
                    BuiltinLibrary.makeFxmlText(type), null, this));
        } catch (ClassNotFoundException | LinkageError | RuntimeException ex) {
            LOG.log(Level.FINE, "Skipping project class " + className, ex);
        }
    }

    private static boolean isPlatformClass(String className) {
        for (String prefix : PLATFORM_PACKAGE_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInsertableControl(Class<?> type) {
        int modifiers = type.getModifiers();
        if (!Node.class.isAssignableFrom(type) || type.isInterface()
                || Modifier.isAbstract(modifiers) || !Modifier.isPublic(modifiers)) {
            return false;
        }
        if (type.getEnclosingClass() != null && !Modifier.isStatic(modifiers)) {
            return false;
        }
        try {
            return Modifier.isPublic(type.getConstructor().getModifiers());
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    @Override
    public Comparator<String> getSectionComparator() {
        return sectionComparator;
    }
}
