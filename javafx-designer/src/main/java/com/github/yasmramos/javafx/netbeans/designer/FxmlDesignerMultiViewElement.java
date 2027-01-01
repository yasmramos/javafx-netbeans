package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import org.netbeans.core.spi.multiview.CloseOperationState;
import org.netbeans.core.spi.multiview.MultiViewElement;
import org.netbeans.core.spi.multiview.MultiViewElementCallback;
import org.openide.awt.UndoRedo;
import org.openide.cookies.EditorCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;

/**
 * Designer perspective shown as a tab inside the FXML editor.
 */
public final class FxmlDesignerMultiViewElement implements MultiViewElement {

    private static final Logger LOG = Logger.getLogger(FxmlDesignerMultiViewElement.class.getName());
    private static final int REFRESH_DELAY_MS = 350;

    private final DataObject dataObject;
    private final FileObject fileObject;
    private final JFXPanel fxPanel = new JFXPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JPanel visualPanel = new JPanel(new java.awt.BorderLayout());
    private final JToolBar toolBar = new JToolBar();
    private final Timer refreshTimer;

    private EditorCookie editorCookie;
    private Document document;
    private SceneBuilderPanel designer;
    private boolean updatingFromDocument;
    private boolean updatingFromDesigner;
    private boolean documentListenerAttached;
    private boolean revisionListenerAttached;
    private boolean initializing;
    private final ChangeListener<Number> revisionListener =
            (observable, oldValue, newValue) -> pushDesignerToDocument();
    private final DocumentListener documentListener = new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent event) {
            scheduleDocumentPush();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            scheduleDocumentPush();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            scheduleDocumentPush();
        }
    };

    public FxmlDesignerMultiViewElement(Lookup lookup) {
        dataObject = lookup.lookup(DataObject.class);
        fileObject = dataObject == null ? null : dataObject.getPrimaryFile();
        refreshTimer = new Timer(REFRESH_DELAY_MS, event -> pushDocumentToDesigner());
        refreshTimer.setRepeats(false);
        buildToolBar();
        visualPanel.add(fxPanel, java.awt.BorderLayout.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        visualPanel.add(statusLabel, java.awt.BorderLayout.SOUTH);
    }

    private void buildToolBar() {
        toolBar.setFloatable(false);
        JButton save = new JButton(NbBundle.getMessage(FxmlDesignerMultiViewElement.class, "LBL_Save"));
        save.addActionListener(event -> saveDocument());
        JButton reload = new JButton(NbBundle.getMessage(FxmlDesignerMultiViewElement.class, "LBL_Reload"));
        reload.addActionListener(event -> reloadDocument());
        toolBar.add(save);
        toolBar.add(reload);
    }

    @Override
    public JComponent getVisualRepresentation() {
        return visualPanel;
    }

    @Override
    public JComponent getToolbarRepresentation() {
        return toolBar;
    }

    @Override
    public Action[] getActions() {
        return new Action[0];
    }

    @Override
    public Lookup getLookup() {
        return dataObject == null ? Lookup.EMPTY : dataObject.getLookup();
    }

    @Override
    public void componentOpened() {
        if (dataObject == null) {
            return;
        }
        try {
            if (document == null) {
                editorCookie = dataObject.getLookup().lookup(EditorCookie.class);
                if (editorCookie == null) {
                    setStatus("MSG_NoEditor");
                    return;
                }
                document = editorCookie.openDocument();
                if (document == null) {
                    setStatus("MSG_NoEditor");
                    return;
                }
            }
            if (!documentListenerAttached) {
                document.addDocumentListener(documentListener);
                documentListenerAttached = true;
            }
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot open FXML document " + fileObject, ex);
            setStatus("MSG_ParseError", FxmlLoadError.describe(ex));
        }
    }

    private void initializeDesigner(String text, URL location) {
        try {
            designer = new SceneBuilderPanel(DesignerLibrary.forFile(fileObject));
            fxPanel.setScene(new Scene(designer, 1100, 700));
            attachRevisionListener();
            pushTextToDesigner(text, location);
        } finally {
            initializing = false;
        }
    }

    private void attachRevisionListener() {
        if (designer != null && !revisionListenerAttached) {
            designer.editorController().getJobManager().revisionProperty()
                    .addListener(revisionListener);
            revisionListenerAttached = true;
        }
    }

    @Override
    public void componentClosed() {
        refreshTimer.stop();
        initializing = false;
        if (document != null && documentListenerAttached) {
            document.removeDocumentListener(documentListener);
            documentListenerAttached = false;
            document = null;
        }
        Platform.runLater(() -> {
            if (designer != null && revisionListenerAttached) {
                designer.editorController().getJobManager().revisionProperty()
                        .removeListener(revisionListener);
                revisionListenerAttached = false;
            }
        });
    }

    @Override
    public void componentShowing() {
        componentOpened();
        if (document == null || initializing) {
            return;
        }
        if (designer != null) {
            Platform.runLater(() -> {
                attachRevisionListener();
                pushDocumentToDesigner();
            });
            return;
        }
        try {
            String text = document.getText(0, document.getLength());
            URL location = fileObject.toURI().toURL();
            initializing = true;
            try {
                Platform.setImplicitExit(false);
                Platform.runLater(() -> initializeDesigner(text, location));
            } catch (RuntimeException ex) {
                initializing = false;
                LOG.log(Level.WARNING, "Cannot start the JavaFX designer", ex);
            }
        } catch (BadLocationException | IOException ex) {
            LOG.log(Level.WARNING, "Cannot read FXML document " + fileObject, ex);
            setStatus("MSG_ParseError", FxmlLoadError.describe(ex));
        }
    }

    @Override
    public void componentHidden() {
    }

    @Override
    public void componentActivated() {
    }

    @Override
    public void componentDeactivated() {
    }

    @Override
    public UndoRedo getUndoRedo() {
        return null;
    }

    @Override
    public void setMultiViewCallback(MultiViewElementCallback callback) {
    }

    @Override
    public CloseOperationState canCloseElement() {
        return CloseOperationState.STATE_OK;
    }

    private void saveDocument() {
        if (editorCookie == null) {
            return;
        }
        try {
            editorCookie.saveDocument();
            setStatus("MSG_Saved");
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot save " + fileObject, ex);
            setStatus("MSG_ParseError", FxmlLoadError.describe(ex));
        }
    }

    private void reloadDocument() {
        if (document == null) {
            return;
        }
        try {
            String text = fileObject.asText("UTF-8");
            replaceDocument(text);
            pushTextToDesigner(text, fileObject.toURI().toURL());
            setStatus("MSG_Reloaded");
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot reload " + fileObject, ex);
            setStatus("MSG_ParseError", FxmlLoadError.describe(ex));
        }
    }

    private void scheduleDocumentPush() {
        if (updatingFromDesigner) {
            return;
        }
        refreshTimer.restart();
    }

    private void pushDocumentToDesigner() {
        if (document == null) {
            return;
        }
        try {
            String text = document.getText(0, document.getLength());
            pushTextToDesigner(text, fileObject.toURI().toURL());
        } catch (BadLocationException | IOException ex) {
            LOG.log(Level.FINE, "Cannot read FXML document", ex);
        }
    }

    private void pushTextToDesigner(String text, URL location) {
        Platform.runLater(() -> {
            if (designer == null) {
                return;
            }
            updatingFromDocument = true;
            try {
                designer.setFxmlTextAndLocation(text, location);
                setStatus("MSG_Loaded");
            } catch (IOException | RuntimeException | LinkageError ex) {
                LOG.log(Level.WARNING, "Cannot parse FXML", ex);
                setStatus("MSG_ParseError", FxmlLoadError.describe(ex));
            } finally {
                updatingFromDocument = false;
            }
        });
    }

    private void setStatus(String key, Object... args) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(
                NbBundle.getMessage(FxmlDesignerMultiViewElement.class, key, args)));
    }

    private void pushDesignerToDocument() {
        if (updatingFromDocument || designer == null) {
            return;
        }
        String text = designer.getFxmlText();
        if (text.isEmpty()) {
            return;
        }
        SwingUtilities.invokeLater(() -> replaceDocument(text));
    }

    private void replaceDocument(String text) {
        if (document == null || updatingFromDesigner) {
            return;
        }
        updatingFromDesigner = true;
        try {
            document.remove(0, document.getLength());
            document.insertString(0, text, null);
        } catch (BadLocationException ex) {
            LOG.log(Level.WARNING, "Cannot update FXML document", ex);
        } finally {
            updatingFromDesigner = false;
        }
    }
}
