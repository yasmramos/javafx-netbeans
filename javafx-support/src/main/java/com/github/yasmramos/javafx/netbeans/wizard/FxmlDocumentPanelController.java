package com.github.yasmramos.javafx.netbeans.wizard;

import java.awt.Component;
import java.nio.file.Path;
import java.util.List;
import javax.swing.event.ChangeListener;
import org.openide.WizardDescriptor;
import org.openide.util.ChangeSupport;
import org.openide.util.HelpCtx;

/**
 * Wizard panel controller for the New JavaFX FXML Document wizard.
 */
final class FxmlDocumentPanelController implements WizardDescriptor.Panel<WizardDescriptor> {

    private final ChangeSupport changeSupport = new ChangeSupport(this);
    private final Path initialRoot;
    private final String initialPackage;
    private FxmlDocumentPanel panel;
    private WizardDescriptor wizard;

    FxmlDocumentPanelController(Path initialRoot, String initialPackage) {
        this.initialRoot = initialRoot;
        this.initialPackage = initialPackage;
    }

    @Override
    public Component getComponent() {
        return panel();
    }

    @Override
    public HelpCtx getHelp() {
        return HelpCtx.DEFAULT_HELP;
    }

    @Override
    public void readSettings(WizardDescriptor settings) {
        wizard = settings;
        Object root = settings.getProperty(FxmlDocumentWizard.PROP_ROOT);
        Object packageName = settings.getProperty(FxmlDocumentWizard.PROP_PACKAGE);
        Object className = settings.getProperty(FxmlDocumentWizard.PROP_CLASS_NAME);
        if (root instanceof Path path) {
            String pkg = packageName instanceof String value ? value : "";
            String name = className instanceof String value ? value : "";
            panel().load(path, pkg, name);
        }
    }

    @Override
    public void storeSettings(WizardDescriptor settings) {
        settings.putProperty(FxmlDocumentWizard.PROP_ROOT, panel().selectedRoot());
        settings.putProperty(FxmlDocumentWizard.PROP_PACKAGE, panel().packageName());
        settings.putProperty(FxmlDocumentWizard.PROP_CLASS_NAME, panel().className());
    }

    @Override
    public boolean isValid() {
        List<String> errors = panel().validationErrors();
        panel().showErrors(errors);
        if (wizard != null) {
            wizard.putProperty(WizardDescriptor.PROP_ERROR_MESSAGE,
                    errors.isEmpty() ? null : String.join(" ", errors));
        }
        return errors.isEmpty();
    }

    @Override
    public void addChangeListener(ChangeListener listener) {
        changeSupport.addChangeListener(listener);
    }

    @Override
    public void removeChangeListener(ChangeListener listener) {
        changeSupport.removeChangeListener(listener);
    }

    private FxmlDocumentPanel panel() {
        if (panel == null) {
            panel = new FxmlDocumentPanel(initialRoot, initialPackage);
            panel.addChangeListener(event -> changeSupport.fireChange());
        }
        return panel;
    }
}
