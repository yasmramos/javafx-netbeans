package com.github.yasmramos.javafx.netbeans.designer;

import java.io.IOException;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import org.openide.cookies.EditorCookie;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.util.NbBundle;
import org.openide.util.lookup.Lookups;
import org.openide.windows.Mode;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;

/**
 * NetBeans editor component that embeds the Scene Builder Kit designer.
 */
public final class JavaFxDesignerTopComponent extends TopComponent {

    private static final Logger LOG = Logger.getLogger(JavaFxDesignerTopComponent.class.getName());
    private static final int REFRESH_DELAY_MS = 350;

    private final FileObject fileObject;
    private final JFXPanel fxPanel = new JFXPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final Timer refreshTimer;

    private EditorCookie editorCookie;
    private Document document;
    private SceneBuilderPanel designer;
    private boolean updatingFromDocument;
    private boolean updatingFromDesigner;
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

    private JavaFxDesignerTopComponent(FileObject fileObject) {
        this.fileObject = fileObject;
        setName(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "LBL_Designer", fileObject.getNameExt()));
        setDisplayName(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "LBL_Designer", fileObject.getNameExt()));
        setToolTipText(fileObject.getPath());
        setLayout(new java.awt.BorderLayout());
        add(createToolBar(), java.awt.BorderLayout.NORTH);
        add(fxPanel, java.awt.BorderLayout.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        add(statusLabel, java.awt.BorderLayout.SOUTH);
        associateLookup(Lookups.fixed(fileObject));
        refreshTimer = new Timer(REFRESH_DELAY_MS, event -> pushDocumentToDesigner());
        refreshTimer.setRepeats(false);
    }

    static void openFor(FileObject fileObject) {
        if (fileObject == null || !isFxml(fileObject)) {
            return;
        }
        for (TopComponent component : WindowManager.getDefault().getRegistry().getOpened()) {
            if (component instanceof JavaFxDesignerTopComponent designerComponent
                    && designerComponent.fileObject.equals(fileObject)) {
                designerComponent.open();
                designerComponent.requestActive();
                return;
            }
        }
        JavaFxDesignerTopComponent component = new JavaFxDesignerTopComponent(fileObject);
        Mode editorMode = WindowManager.getDefault().findMode("editor");
        if (editorMode != null) {
            editorMode.dockInto(component);
        }
        component.open();
        component.requestActive();
    }

    static boolean isFxml(FileObject fileObject) {
        return fileObject != null
                && !fileObject.isFolder()
                && "fxml".equalsIgnoreCase(fileObject.getExt());
    }

    @Override
    public int getPersistenceType() {
        return TopComponent.PERSISTENCE_NEVER;
    }

    @Override
    protected void componentOpened() {
        super.componentOpened();
        if (designer != null) {
            return;
        }
        try {
            DataObject dataObject = DataObject.find(fileObject);
            editorCookie = dataObject.getLookup().lookup(EditorCookie.class);
            if (editorCookie == null) {
                statusLabel.setText(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "MSG_NoEditor"));
                return;
            }
            document = editorCookie.openDocument();
            String text = document.getText(0, document.getLength());
            URL location = fileObject.toURI().toURL();
            Platform.setImplicitExit(false);
            Platform.runLater(() -> initializeDesigner(text, location));
            document.addDocumentListener(documentListener);
        } catch (IOException | BadLocationException ex) {
            LOG.log(Level.WARNING, "Cannot open FXML document " + fileObject, ex);
            statusLabel.setText(FxmlLoadError.describe(ex));
        }
    }

    private void initializeDesigner(String text, URL location) {
        designer = new SceneBuilderPanel(DesignerLibrary.forFile(fileObject));
        fxPanel.setScene(new Scene(designer, 1100, 700));
        designer.editorController().getJobManager().revisionProperty()
                .addListener(revisionListener);
        pushTextToDesigner(text, location);
    }

    @Override
    protected void componentClosed() {
        super.componentClosed();
        refreshTimer.stop();
        if (document != null) {
            document.removeDocumentListener(documentListener);
        }
        Platform.runLater(() -> {
            if (designer != null) {
                designer.editorController().getJobManager().revisionProperty()
                        .removeListener(revisionListener);
                designer = null;
            }
            fxPanel.setScene(null);
        });
    }

    private JToolBar createToolBar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        JButton save = new JButton(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "LBL_Save"));
        save.addActionListener(event -> saveDocument());
        JButton reload = new JButton(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "LBL_Reload"));
        reload.addActionListener(event -> reloadDocument());
        toolbar.add(save);
        toolbar.add(reload);
        return toolbar;
    }

    private void saveDocument() {
        if (editorCookie == null) {
            return;
        }
        try {
            editorCookie.saveDocument();
            statusLabel.setText(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "MSG_Saved"));
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot save " + fileObject, ex);
            statusLabel.setText(FxmlLoadError.describe(ex));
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
            statusLabel.setText(NbBundle.getMessage(JavaFxDesignerTopComponent.class, "MSG_Reloaded"));
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Cannot reload " + fileObject, ex);
            statusLabel.setText(FxmlLoadError.describe(ex));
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
                NbBundle.getMessage(JavaFxDesignerTopComponent.class, key, args)));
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
