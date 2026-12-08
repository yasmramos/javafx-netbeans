package com.github.yasmramos.javafx.netbeans.util;

import com.github.yasmramos.javafx.netbeans.generator.JavaNames;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/**
 * Derives Maven project roots and package names from the current selection.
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
                    || Files.isDirectory(current.resolve("src/main/java"))) {
                return current;
            }
        }
        return start;
    }

    public static String packageName(FileObject selected) {
        Path folder = selectedFolder(selected);
        if (folder == null) {
            return "";
        }
        String path = folder.toString().replace(File.separatorChar, '/');
        for (String marker : new String[]{"/src/main/java", "/src/main/resources"}) {
            int index = path.indexOf(marker);
            if (index >= 0) {
                String relative = path.substring(index + marker.length()).replaceAll("^/+", "");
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
