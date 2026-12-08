package com.github.yasmramos.javafx.netbeans.actions;

import java.io.File;
import java.nio.file.Path;
import org.netbeans.api.project.Project;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.nodes.Node;

/**
 * Resolves the single project selected in a project context menu.
 */
final class ProjectNodes {

    private ProjectNodes() {
    }

    static Project single(Node[] nodes) {
        if (nodes == null || nodes.length != 1) {
            return null;
        }
        return nodes[0].getLookup().lookup(Project.class);
    }

    static Path root(Project project) {
        if (project == null) {
            return null;
        }
        FileObject directory = project.getProjectDirectory();
        File file = FileUtil.toFile(directory);
        return file == null ? null : file.toPath();
    }

    static Path singleRoot(Node[] nodes) {
        return root(single(nodes));
    }
}
