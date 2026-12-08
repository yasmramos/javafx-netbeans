package com.github.yasmramos.javafx.netbeans.designer;

import org.netbeans.core.spi.multiview.MultiViewElement;
import org.netbeans.core.spi.multiview.text.MultiViewEditorElement;
import org.openide.cookies.EditorCookie;
import org.openide.loaders.DataObject;
import org.openide.text.CloneableEditorSupport;
import org.openide.util.Lookup;
import org.openide.util.lookup.Lookups;

/**
 * Creates the source and designer perspectives declared in the module layer.
 */
public final class FxmlMultiViewDescriptions {

    private FxmlMultiViewDescriptions() {
    }

    public static MultiViewElement createSourceElement(Lookup lookup) {
        EditorCookie cookie = lookup.lookup(EditorCookie.class);
        if (cookie == null) {
            DataObject dataObject = lookup.lookup(DataObject.class);
            if (dataObject != null) {
                cookie = dataObject.getLookup().lookup(EditorCookie.class);
            }
        }
        if (cookie instanceof CloneableEditorSupport support) {
            return new MultiViewEditorElement(Lookups.fixed(support));
        }
        throw new IllegalStateException("No CloneableEditorSupport in " + lookup);
    }

    public static MultiViewElement createDesignerElement(Lookup lookup) {
        return new FxmlDesignerMultiViewElement(lookup);
    }
}
