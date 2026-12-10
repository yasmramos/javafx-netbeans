package com.github.yasmramos.javafx.netbeans.util;

import com.github.yasmramos.javafx.netbeans.generator.JavaNames;
import com.github.yasmramos.javafx.netbeans.generator.ProjectLayout;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/**
 * Derives project roots and package names from the current selection.
 */
public final class ProjectContext {

    private ProjectContext() {
    }

    public static Path projectRoot(FileObject selected) {
        Path start = selectedFolder(selected);
        if (start == null) {
            return null;
        }
        for (Path current = start; current != null; current = current.getParent()) {
            if (Files.isRegularFile(current.resolve("pom.xml"))
                    || Files.isRegularFile(current.resolve("build.xml"))
                    || Files.isRegularFile(current.resolve("nbproject/project.xml"))
                    || Files.isDirectory(current.resolve("src/main/java"))) {
                return current;
            }
        }
        return start;
    }

    public static String packageName(FileObject selected) {
        Path folder = selectedFolder(selected);
        Path root = projectRoot(selected);
        if (folder == null || root == null) {
            return "";
        }
        ProjectLayout layout = ProjectLayout.forProject(root);
        List<Path> roots = new ArrayList<>();
        roots.addAll(layout.sourceRoots());
        roots.addAll(layout.resourceRoots());
        for (Path candidate : roots) {
            Path normalized = candidate.toAbsolutePath().normalize();
            if (folder.startsWith(normalized)) {
                String relative = normalized.relativize(folder).toString()
                        .replace(File.separatorChar, '/');
                String packageName = relative.replace('/', '.');
                return JavaNames.isValidPackage(packageName) ? packageName : "";
            }
        }
        return "";
    }

    private static Path selectedFolder(FileObject selected) {
        if (selected == null) {
            return null;
        }
        FileObject folder = selected.isFolder() ? selected : selected.getParent();
        if (folder == null) {
            return null;
        }
        File file = FileUtil.toFile(folder);
        return file == null ? null : file.toPath().toAbsolutePath().normalize();
    }
}
