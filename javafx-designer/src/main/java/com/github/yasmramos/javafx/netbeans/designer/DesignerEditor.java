package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.netbeans.core.api.multiview.MultiViewHandler;
import org.netbeans.core.api.multiview.MultiViewPerspective;
import org.netbeans.core.api.multiview.MultiViews;
import org.openide.cookies.EditorCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;

/**
 * Selects the designer perspective of an FXML editor.
 */
final class DesignerEditor {

    private static final Logger LOG = Logger.getLogger(DesignerEditor.class.getName());
    private static final String DESIGN_PERSPECTIVE = "fxml.design";

    private DesignerEditor() {
    }

    static boolean openDesign(FileObject fileObject) {
        if (!JavaFxDesignerTopComponent.isFxml(fileObject)) {
            return false;
        }
        try {
            DataObject dataObject = DataObject.find(fileObject);
            EditorCookie editorCookie = dataObject.getLookup().lookup(EditorCookie.class);
            if (editorCookie == null) {
                return false;
            }
            editorCookie.open();
            return openDesign(findEditor(dataObject));
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot open FXML editor " + fileObject, ex);
            return false;
        }
    }

    static boolean openDesign(TopComponent editor) {
        if (editor == null) {
            return false;
        }
        MultiViewHandler handler = MultiViews.findMultiViewHandler(editor);
        if (handler == null) {
            return false;
        }
        for (MultiViewPerspective perspective : handler.getPerspectives()) {
            if (DESIGN_PERSPECTIVE.equals(perspective.preferredID())) {
                handler.requestActive(perspective);
                editor.requestActive();
                return true;
            }
        }
        return false;
    }

    static FileObject fileObject(TopComponent component) {
        if (component == null) {
            return null;
        }
        FileObject fileObject = component.getLookup().lookup(FileObject.class);
        if (fileObject != null) {
            return fileObject;
        }
        DataObject dataObject = component.getLookup().lookup(DataObject.class);
        return dataObject == null ? null : dataObject.getPrimaryFile();
    }

    private static TopComponent findEditor(DataObject dataObject) {
        for (TopComponent component : WindowManager.getDefault().getRegistry().getOpened()) {
            if (component.getLookup().lookup(DataObject.class) == dataObject) {
                return component;
            }
        }
        return null;
    }
}
