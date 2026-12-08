package com.github.yasmramos.javafx.netbeans.designer;

import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.nodes.Node;
import org.openide.util.HelpCtx;
import org.openide.util.NbBundle;
import org.openide.util.actions.NodeAction;

/**
 * Opens an FXML file in the embedded Scene Builder designer.
 */
public final class OpenJavaFxDesignerAction extends NodeAction {

    @Override
    protected void performAction(Node[] nodes) {
        if (nodes.length != 1) {
            return;
        }
        FileObject fileObject = fileObject(nodes[0]);
        if (JavaFxDesignerTopComponent.isFxml(fileObject)) {
            if (!DesignerEditor.openDesign(fileObject)) {
                JavaFxDesignerTopComponent.openFor(fileObject);
            }
        }
    }

    @Override
    protected boolean enable(Node[] nodes) {
        return nodes.length == 1 && JavaFxDesignerTopComponent.isFxml(fileObject(nodes[0]));
    }

    @Override
    public String getName() {
        return NbBundle.getMessage(OpenJavaFxDesignerAction.class, "CTL_OpenDesigner");
    }

    @Override
    public HelpCtx getHelpCtx() {
        return HelpCtx.DEFAULT_HELP;
    }

    private static FileObject fileObject(Node node) {
        FileObject fileObject = node.getLookup().lookup(FileObject.class);
        if (fileObject == null) {
            DataObject dataObject = node.getLookup().lookup(DataObject.class);
            if (dataObject != null) {
                fileObject = dataObject.getPrimaryFile();
            }
        }
        return fileObject;
    }
}
