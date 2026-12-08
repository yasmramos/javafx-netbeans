package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.wizard.JavaFxProjectWizard;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * File &gt; New JavaFX Project...
 *
 * <p>Registered from {@code layer.xml}; the action is stateless so the layer
 * uses the always-enabled delegate factory.</p>
 */
public final class NewJavaFxProjectAction implements ActionListener {

    @Override
    public void actionPerformed(ActionEvent event) {
        JavaFxProjectWizard.open();
    }
}
