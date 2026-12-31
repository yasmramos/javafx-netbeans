package com.github.yasmramos.javafx.netbeans.designer;

import com.oracle.javafx.scenebuilder.kit.editor.EditorController;
import com.oracle.javafx.scenebuilder.kit.editor.panel.content.ContentPanelController;
import com.oracle.javafx.scenebuilder.kit.editor.panel.hierarchy.HierarchyPanelController;
import com.oracle.javafx.scenebuilder.kit.editor.panel.info.InfoPanelController;
import com.oracle.javafx.scenebuilder.kit.editor.panel.inspector.InspectorPanelController;
import com.oracle.javafx.scenebuilder.kit.editor.panel.library.LibraryPanelController;
import com.oracle.javafx.scenebuilder.kit.library.BuiltinLibrary;
import com.oracle.javafx.scenebuilder.kit.library.Library;
import com.oracle.javafx.scenebuilder.kit.preferences.MavenPreferences;
import java.io.IOException;
import java.net.URL;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.openide.util.NbBundle;

/**
 * JavaFX panel that hosts the Scene Builder Kit designer.
 *
 * <p>This class must be created and used on the JavaFX application thread.</p>
 */
final class SceneBuilderPanel extends BorderPane {

    private final EditorController editorController = new EditorController();
    private final ContentPanelController contentPanelController =
            new ContentPanelController(editorController);
    private final HierarchyPanelController hierarchyPanelController =
            new HierarchyPanelController(editorController);
    private final LibraryPanelController libraryPanelController =
            new LibraryPanelController(editorController, new MavenPreferences());
    private final InspectorPanelController inspectorPanelController =
            new InspectorPanelController(editorController);
    private final StackPane workspace = new StackPane();
    private final Label messageLabel = new Label();

    private String errorMessage;

    SceneBuilderPanel() {
        this(BuiltinLibrary.getLibrary());
    }

    SceneBuilderPanel(Library library) {
        editorController.setLibrary(library);
        setLeft(createLeftSide());
        setCenter(createWorkspace());
        setRight(createInspector());
        sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                URL stylesheet = SceneBuilderPanel.class.getResource("scenebuilder.css");
                if (stylesheet != null) {
                    newScene.getStylesheets().add(stylesheet.toExternalForm());
                }
            }
        });
    }

    EditorController editorController() {
        return editorController;
    }

    /**
     * Loads the FXML text and, when it cannot be loaded, shows the reason in
     * the design area.
     *
     * @throws IOException if the text cannot be loaded.
     */
    void setFxmlTextAndLocation(String text, URL location) throws IOException {
        try {
            editorController.setFxmlTextAndLocation(text, location);
            hideError();
        } catch (IOException | RuntimeException | LinkageError ex) {
            // Scene Builder only wraps IOException/RuntimeException, so a class
            // from the project can surface here as a LinkageError.
            showError(ex);
            throw ex;
        }
    }

    String getFxmlText() {
        return editorController.canGetFxmlText() ? editorController.getFxmlText(true) : "";
    }

    /**
     * Returns the reason why the last load failed, or {@code null} when the
     * designer holds a document.
     */
    String getErrorMessage() {
        return errorMessage;
    }

    private void showError(Throwable failure) {
        if (editorController.getFxomDocument() != null) {
            // A previous document is still on screen; the caller reports the failure.
            return;
        }
        errorMessage = FxmlLoadError.describe(failure);
        messageLabel.setText(NbBundle.getMessage(SceneBuilderPanel.class, "MSG_CannotDisplay")
                + "\n\n" + errorMessage
                + "\n\n" + NbBundle.getMessage(SceneBuilderPanel.class, "MSG_FixAndReload"));
        messageLabel.setVisible(true);
    }

    private void hideError() {
        errorMessage = null;
        messageLabel.setVisible(false);
    }

    private Node createWorkspace() {
        messageLabel.getStyleClass().add("designer-message");
        messageLabel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        messageLabel.setVisible(false);
        workspace.getChildren().addAll(contentPanelController.getPanelRoot(), messageLabel);
        return workspace;
    }

    private Node createLeftSide() {
        VBox libraryBox = titled("Library", libraryPanelController.getPanelRoot());
        VBox hierarchy = titled("Hierarchy", hierarchyPanelController.getPanelRoot());
        VBox info = titled("Controller", new InfoPanelController(editorController).getPanelRoot());
        SplitPane left = new SplitPane(libraryBox, hierarchy, info);
        left.setOrientation(Orientation.VERTICAL);
        left.setDividerPositions(0.55, 0.85);
        left.setPrefWidth(280);
        SplitPane.setResizableWithParent(left, Boolean.FALSE);
        return left;
    }

    private Node createInspector() {
        VBox inspector = titled("Inspector", inspectorPanelController.getPanelRoot());
        inspector.setPrefWidth(320);
        SplitPane.setResizableWithParent(inspector, Boolean.FALSE);
        return inspector;
    }

    private static VBox titled(String title, Node content) {
        Label label = new Label(title);
        label.getStyleClass().add("panel-header");
        VBox.setVgrow(content, Priority.ALWAYS);
        return new VBox(label, content);
    }
}
