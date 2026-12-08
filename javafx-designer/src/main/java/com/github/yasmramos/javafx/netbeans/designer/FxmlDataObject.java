package com.github.yasmramos.javafx.netbeans.designer;

import org.openide.cookies.EditorCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObjectExistsException;
import org.openide.loaders.MultiFileLoader;
import org.openide.loaders.XMLDataObject;
import org.openide.util.Lookup;
import org.openide.util.lookup.Lookups;
import org.openide.util.lookup.ProxyLookup;

/**
 * XML data object for FXML files. The dedicated MIME type keeps the designer
 * perspective out of ordinary XML editors.
 */
public final class FxmlDataObject extends XMLDataObject {

    private FxmlEditorSupport editorSupport;

    public FxmlDataObject(FileObject primaryFile, MultiFileLoader loader)
            throws DataObjectExistsException {
        super(primaryFile, loader);
    }

    @Override
    protected EditorCookie createEditorCookie() {
        editorSupport = new FxmlEditorSupport(this, getPrimaryEntry(), getCookieSet().getLookup());
        return editorSupport;
    }

    @Override
    public Lookup getLookup() {
        return new ProxyLookup(getCookieSet().getLookup(), Lookups.singleton(this));
    }
}
