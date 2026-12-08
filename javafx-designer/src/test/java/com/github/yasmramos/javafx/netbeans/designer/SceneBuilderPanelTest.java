package com.github.yasmramos.javafx.netbeans.designer;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oracle.javafx.scenebuilder.kit.editor.job.atomic.ModifyFxIdJob;
import com.oracle.javafx.scenebuilder.kit.fxom.FXOMObject;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SceneBuilderPanelTest {

    private static boolean started;

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "JavaFX needs a display");
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        started = latch.await(30, TimeUnit.SECONDS);
        Assumptions.assumeTrue(started, "JavaFX toolkit did not start");
    }

    @AfterAll
    static void stopJavaFx() {
        if (started) {
            Platform.exit();
        }
    }

    @Test
    void loadsAndRendersFxml() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<String> text = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                SceneBuilderPanel panel = new SceneBuilderPanel();
                File file = File.createTempFile("designer-", ".fxml");
                file.deleteOnExit();
                panel.setFxmlTextAndLocation("""
                        <?import javafx.scene.control.Label?>
                        <?import javafx.scene.layout.AnchorPane?>
                        <AnchorPane xmlns="http://javafx.com/javafx/23.0.1"
                                    xmlns:fx="http://javafx.com/fxml/1">
                          <Label text="Hello"/>
                        </AnchorPane>
                        """, file.toURI().toURL());
                var fxomDocument = panel.editorController().getFxomDocument();
                javafx.scene.Parent sceneGraphRoot =
                        (javafx.scene.Parent) fxomDocument.getSceneGraphRoot();
                FXOMObject label = fxomDocument.searchWithSceneGraphObject(
                        sceneGraphRoot.getChildrenUnmodifiable().get(0));
                panel.editorController().getJobManager().push(
                        new ModifyFxIdJob(label, "helloLabel", panel.editorController()));
                text.set(panel.getFxmlText());
            } catch (Throwable ex) {
                failure.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "Scene Builder did not finish");
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        assertTrue(text.get().contains("AnchorPane"));
        assertTrue(text.get().contains("Hello"));
        assertTrue(text.get().contains("fx:id=\"helloLabel\""));
    }
}
