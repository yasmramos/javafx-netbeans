package com.github.yasmramos.javafx.netbeans.designer;

import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;

/**
 * Opens the designer for the FXML file in the active editor.
 */
public final class OpenActiveDesignerAction extends AbstractAction {

    public OpenActiveDesignerAction() {
        putValue(NAME, NbBundle.getMessage(OpenActiveDesignerAction.class, "CTL_OpenActiveDesigner"));
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        TopComponent active = WindowManager.getDefault().getRegistry().getActivated();
        FileObject fileObject = DesignerEditor.fileObject(active);
        if (JavaFxDesignerTopComponent.isFxml(fileObject)) {
            if (!DesignerEditor.openDesign(active)) {
                JavaFxDesignerTopComponent.openFor(fileObject);
            }
        } else {
            DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                    NbBundle.getMessage(OpenActiveDesignerAction.class, "MSG_NoFxmlActive"),
                    NotifyDescriptor.INFORMATION_MESSAGE));
        }
    }
}
