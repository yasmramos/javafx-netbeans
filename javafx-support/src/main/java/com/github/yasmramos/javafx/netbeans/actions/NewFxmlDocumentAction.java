package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.wizard.FxmlDocumentWizard;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * File &gt; New JavaFX FXML Document...
 *
 * <p>Registered from {@code layer.xml}.</p>
 */
public final class NewFxmlDocumentAction implements ActionListener {

    @Override
    public void actionPerformed(ActionEvent event) {
        FxmlDocumentWizard.open();
    }
}
