package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import org.netbeans.core.api.multiview.MultiViews;
import org.openide.filesystems.FileLock;
import org.openide.filesystems.FileObject;
import org.openide.cookies.CloseCookie;
import org.openide.cookies.EditCookie;
import org.openide.cookies.EditorCookie;
import org.openide.cookies.OpenCookie;
import org.openide.loaders.MultiDataObject;
import org.openide.text.DataEditorSupport;
import org.openide.util.Lookup;
import org.openide.util.lookup.Lookups;
import org.openide.windows.CloneableTopComponent;
import org.openide.windows.Mode;
import org.openide.windows.WindowManager;

/**
 * Editor support that builds the FXML source/designer multi-view.
 */
final class FxmlEditorSupport extends DataEditorSupport
        implements EditorCookie.Observable, OpenCookie, EditCookie, CloseCookie {

    FxmlEditorSupport(FxmlDataObject dataObject, MultiDataObject.Entry entry, Lookup lookup) {
        super(dataObject, Lookups.fixed(dataObject, entry, lookup), new FxmlEnv(dataObject));
    }

    @Override
    protected boolean asynchronousOpen() {
        return true;
    }

    @Override
    protected CloneableTopComponent createCloneableTopComponent() {
        FxmlDataObject dataObject = (FxmlDataObject) getDataObject();
        CloneableTopComponent component =
                MultiViews.createCloneableMultiView("text/x-fxml", dataObject);
        Mode editorMode = WindowManager.getDefault().findMode("editor");
        if (editorMode != null) {
            editorMode.dockInto(component);
        }
        return component;
    }

    private static final class FxmlEnv extends DataEditorSupport.Env {

        private final FxmlDataObject dataObject;

        FxmlEnv(FxmlDataObject dataObject) {
            super(dataObject);
            this.dataObject = dataObject;
        }

        @Override
        protected FileObject getFile() {
            return dataObject.getPrimaryFile();
        }

        @Override
        protected FileLock takeLock() throws IOException {
            return dataObject.getPrimaryEntry().takeLock();
        }

        @Override
        public String getMimeType() {
            return "text/xml";
        }
    }
}
