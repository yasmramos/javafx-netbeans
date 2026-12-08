package com.github.yasmramos.javafx.netbeans.project;

import java.io.File;
import javax.swing.JComponent;
import org.netbeans.api.project.Project;
import org.netbeans.spi.project.ui.support.ProjectCustomizer;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;

/**
 * Adds a JavaFX category to the Maven project properties dialog.
 */
public final class JavaFxProjectCustomizerProvider
        implements ProjectCustomizer.CompositeCategoryProvider {

    @Override
    public ProjectCustomizer.Category createCategory(Lookup context) {
        Project project = context.lookup(Project.class);
        if (!isJavaFxProject(project)) {
            return null;
        }
        return ProjectCustomizer.Category.create("JavaFX",
                NbBundle.getMessage(JavaFxProjectCustomizerProvider.class, "ProjectCustomizer_DisplayName"),
                null);
    }

    @Override
    public JComponent createComponent(ProjectCustomizer.Category category, Lookup context) {
        JavaFxProjectCustomizerPanel panel = new JavaFxProjectCustomizerPanel(
                context.lookup(Project.class), category);
        category.setStoreListener(event -> panel.save());
        return panel;
    }

    private static boolean isJavaFxProject(Project project) {
        if (project == null) {
            return false;
        }
        FileObject directory = project.getProjectDirectory();
        File file = FileUtil.toFile(directory);
        return file != null && JavaFxProjectDetector.isJavaFxProject(file.toPath());
    }
}
