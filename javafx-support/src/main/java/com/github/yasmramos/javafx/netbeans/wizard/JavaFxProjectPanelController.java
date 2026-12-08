package com.github.yasmramos.javafx.netbeans.wizard;

import com.github.yasmramos.javafx.netbeans.generator.JavaFxProjectSpec;
import java.awt.Component;
import java.nio.file.Path;
import java.util.List;
import javax.swing.event.ChangeListener;
import org.openide.WizardDescriptor;
import org.openide.util.ChangeSupport;
import org.openide.util.HelpCtx;

/**
 * Wizard panel controller that turns the visual panel into a project specification.
 */
final class JavaFxProjectPanelController implements WizardDescriptor.Panel<WizardDescriptor> {

    private final ChangeSupport changeSupport = new ChangeSupport(this);
    private JavaFxProjectPanel panel;
    private WizardDescriptor wizard;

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
        Object spec = settings.getProperty(JavaFxProjectWizard.PROP_SPEC);
        Object location = settings.getProperty(JavaFxProjectWizard.PROP_LOCATION);
        if (spec instanceof JavaFxProjectSpec projectSpec && location instanceof Path path) {
            panel().load(projectSpec, path);
        } else {
            panel().loadDefaults();
        }
    }

    @Override
    public void storeSettings(WizardDescriptor settings) {
        settings.putProperty(JavaFxProjectWizard.PROP_SPEC, panel().spec());
        settings.putProperty(JavaFxProjectWizard.PROP_LOCATION, panel().selectedLocation());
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

    private JavaFxProjectPanel panel() {
        if (panel == null) {
            panel = new JavaFxProjectPanel();
            panel.addChangeListener(event -> changeSupport.fireChange());
        }
        return panel;
    }
}
