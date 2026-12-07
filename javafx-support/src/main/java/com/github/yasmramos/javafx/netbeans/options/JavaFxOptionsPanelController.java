package com.github.yasmramos.javafx.netbeans.options;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import javax.swing.JComponent;
import org.netbeans.spi.options.OptionsPanelController;
import org.openide.util.HelpCtx;
import org.openide.util.Lookup;

/**
 * Registers the JavaFX page under Tools &gt; Options &gt; Advanced.
 *
 * <p>The page is declared in {@code layer.xml}.</p>
 */
public final class JavaFxOptionsPanelController extends OptionsPanelController {

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private JavaFxOptionsPanel panel;

    @Override
    public void update() {
        panel().load();
    }

    @Override
    public void applyChanges() {
        panel().store();
    }

    @Override
    public void cancel() {
        // Nothing to roll back: the panel is reloaded by update().
    }

    @Override
    public boolean isValid() {
        return panel().isValidInput();
    }

    @Override
    public boolean isChanged() {
        return panel().isChanged();
    }

    @Override
    public JComponent getComponent(Lookup masterLookup) {
        return panel();
    }

    @Override
    public HelpCtx getHelpCtx() {
        return HelpCtx.DEFAULT_HELP;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    private JavaFxOptionsPanel panel() {
        if (panel == null) {
            panel = new JavaFxOptionsPanel();
            panel.addPropertyChangeListener("modified", event -> {
                changes.firePropertyChange(OptionsPanelController.PROP_CHANGED, null, null);
                changes.firePropertyChange(OptionsPanelController.PROP_VALID, null, null);
            });
        }
        return panel;
    }
}
