package com.github.yasmramos.javafx.netbeans.util;

import java.io.IOException;
import java.nio.file.Path;
import org.netbeans.api.project.Project;
import org.netbeans.api.project.ProjectManager;
import org.netbeans.api.project.ui.OpenProjects;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.util.Exceptions;

/**
 * Opens a freshly generated project in the IDE when a project type is available.
 */
public final class ProjectOpener {

    private ProjectOpener() {
    }

    public static boolean open(Path directory) {
        FileObject folder = FileUtil.toFileObject(directory.toFile());
        if (folder == null) {
            return false;
        }
        try {
            Project project = ProjectManager.getDefault().findProject(folder);
            if (project == null) {
                return false;
            }
            OpenProjects.getDefault().open(new Project[]{project}, false);
            OpenProjects.getDefault().setMainProject(project);
            return true;
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
            return false;
        }
    }
}
