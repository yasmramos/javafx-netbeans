package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObjectExistsException;
import org.openide.loaders.ExtensionList;
import org.openide.loaders.MultiDataObject;
import org.openide.loaders.UniFileLoader;

/**
 * Loads FXML files with a dedicated MIME type so the editor can expose the
 * designer perspective without adding it to every XML file.
 */
public final class FxmlDataLoader extends UniFileLoader {

    public FxmlDataLoader() {
        super(FxmlDataObject.class.getName());
    }

    @Override
    protected void initialize() {
        super.initialize();
        ExtensionList extensions = getExtensions();
        extensions.addExtension("fxml");
        extensions.addMimeType("text/x-fxml");
        setExtensions(extensions);
    }

    @Override
    protected String actionsContext() {
        return "Loaders/text/xml/Actions/";
    }

    @Override
    protected MultiDataObject createMultiObject(FileObject primaryFile)
            throws DataObjectExistsException, IOException {
        return new FxmlDataObject(primaryFile, this);
    }
}
