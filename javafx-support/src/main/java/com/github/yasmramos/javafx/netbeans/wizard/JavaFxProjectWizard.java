package com.github.yasmramos.javafx.netbeans.wizard;

import com.github.yasmramos.javafx.netbeans.generator.JavaFxProjectGenerator;
import com.github.yasmramos.javafx.netbeans.generator.JavaFxProjectSpec;
import com.github.yasmramos.javafx.netbeans.options.JavaFxSettings;
import com.github.yasmramos.javafx.netbeans.util.ProjectOpener;
import java.awt.Dialog;
import java.io.IOException;
import java.nio.file.Path;
import java.text.MessageFormat;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.WizardDescriptor;
import org.openide.awt.StatusDisplayer;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;

/**
 * Entry point of the New JavaFX Project wizard.
 */
public final class JavaFxProjectWizard {

    static final String PROP_SPEC = "javafx.project.spec";
    static final String PROP_LOCATION = "javafx.project.location";

    private JavaFxProjectWizard() {
    }

    public static void open() {
        WizardDescriptor wizard = new WizardDescriptor(
                new WizardDescriptor.Panel[]{new JavaFxProjectPanelController()});
        wizard.setTitleFormat(new MessageFormat("{0}"));
        wizard.setTitle(NbBundle.getMessage(JavaFxProjectWizard.class, "TITLE_NewJavaFxProject"));

        Dialog dialog = DialogDisplayer.getDefault().createDialog(wizard);
        dialog.setVisible(true);
        dialog.toFront();

        if (wizard.getValue() != WizardDescriptor.FINISH_OPTION) {
            return;
        }

        JavaFxProjectSpec spec = (JavaFxProjectSpec) wizard.getProperty(PROP_SPEC);
        Path location = (Path) wizard.getProperty(PROP_LOCATION);
        if (spec == null || location == null) {
            return;
        }

        try {
            Path root = new JavaFxProjectGenerator().generate(spec, location);
            JavaFxSettings.setLastLocation(location);
            if (!ProjectOpener.open(root)) {
                StatusDisplayer.getDefault().setStatusText(NbBundle.getMessage(
                        JavaFxProjectWizard.class, "MSG_ProjectGenerated", root.toString()));
            }
        } catch (IOException | IllegalArgumentException ex) {
            Exceptions.printStackTrace(ex);
            DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                    NbBundle.getMessage(JavaFxProjectWizard.class, "MSG_GenerationFailed",
                            String.valueOf(ex.getMessage())),
                    NotifyDescriptor.ERROR_MESSAGE));
        }
    }
}
