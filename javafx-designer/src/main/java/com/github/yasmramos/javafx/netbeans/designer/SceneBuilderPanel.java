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
import javafx.scene.layout.VBox;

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

    SceneBuilderPanel() {
        this(BuiltinLibrary.getLibrary());
    }

    SceneBuilderPanel(Library library) {
        editorController.setLibrary(library);
        setLeft(createLeftSide());
        setCenter(contentPanelController.getPanelRoot());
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

    void setFxmlTextAndLocation(String text, URL location) throws IOException {
        editorController.setFxmlTextAndLocation(text, location);
    }

    String getFxmlText() {
        return editorController.canGetFxmlText() ? editorController.getFxmlText(true) : "";
    }

    private Node createLeftSide() {
        VBox library = titled("Library", libraryPanelController.getPanelRoot());
        VBox hierarchy = titled("Hierarchy", hierarchyPanelController.getPanelRoot());
        VBox info = titled("Controller", new InfoPanelController(editorController).getPanelRoot());
        SplitPane left = new SplitPane(library, hierarchy, info);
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
