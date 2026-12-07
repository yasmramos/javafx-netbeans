package com.github.yasmramos.javafx.netbeans.wizard;

import com.github.yasmramos.javafx.netbeans.generator.FxmlDocumentGenerator;
import com.github.yasmramos.javafx.netbeans.options.JavaFxSettings;
import com.github.yasmramos.javafx.netbeans.util.ProjectContext;
import java.awt.Dialog;
import java.io.IOException;
import java.nio.file.Path;
import java.text.MessageFormat;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.WizardDescriptor;
import org.openide.awt.StatusDisplayer;
import org.openide.cookies.OpenCookie;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.loaders.DataObject;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;
import org.openide.util.Utilities;

/**
 * Entry point of the New JavaFX FXML Document wizard.
 */
public final class FxmlDocumentWizard {

    static final String PROP_ROOT = "javafx.fxml.root";
    static final String PROP_PACKAGE = "javafx.fxml.package";
    static final String PROP_CLASS_NAME = "javafx.fxml.class";

    private FxmlDocumentWizard() {
    }

    public static void open() {
        FileObject selected = Utilities.actionsGlobalContext().lookup(FileObject.class);
        Path root = ProjectContext.projectRoot(selected);
        String packageName = ProjectContext.packageName(selected);
        if (root == null) {
            root = JavaFxSettings.lastLocation();
        }

        WizardDescriptor wizard = new WizardDescriptor(
                new WizardDescriptor.Panel[]{new FxmlDocumentPanelController(root, packageName)});
        wizard.setTitleFormat(new MessageFormat("{0}"));
        wizard.setTitle(NbBundle.getMessage(FxmlDocumentWizard.class, "TITLE_NewFxmlDocument"));

        Dialog dialog = DialogDisplayer.getDefault().createDialog(wizard);
        dialog.setVisible(true);
        dialog.toFront();

        if (wizard.getValue() != WizardDescriptor.FINISH_OPTION) {
            return;
        }

        Path projectRoot = (Path) wizard.getProperty(PROP_ROOT);
        String pkg = (String) wizard.getProperty(PROP_PACKAGE);
        String className = (String) wizard.getProperty(PROP_CLASS_NAME);
        if (projectRoot == null || pkg == null || className == null) {
            return;
        }

        try {
            Path fxml = new FxmlDocumentGenerator().generate(projectRoot, pkg, className);
            JavaFxSettings.setLastLocation(projectRoot);
            openInEditor(fxml);
            StatusDisplayer.getDefault().setStatusText(NbBundle.getMessage(
                    FxmlDocumentWizard.class, "MSG_FxmlGenerated", fxml.toString()));
        } catch (IOException | IllegalArgumentException ex) {
            Exceptions.printStackTrace(ex);
            DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                    NbBundle.getMessage(FxmlDocumentWizard.class, "MSG_FxmlGenerationFailed",
                            String.valueOf(ex.getMessage())),
                    NotifyDescriptor.ERROR_MESSAGE));
        }
    }

    private static void openInEditor(Path file) throws IOException {
        FileObject fileObject = FileUtil.toFileObject(file.toFile());
        if (fileObject == null) {
            return;
        }
        OpenCookie cookie = DataObject.find(fileObject).getLookup().lookup(OpenCookie.class);
        if (cookie != null) {
            cookie.open();
        }
    }
}
