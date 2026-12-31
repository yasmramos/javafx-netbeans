package com.github.yasmramos.javafx.netbeans.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oracle.javafx.scenebuilder.kit.editor.job.atomic.ModifyFxIdJob;
import com.oracle.javafx.scenebuilder.kit.fxom.FXOMObject;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SceneBuilderPanelTest {

    private static final String FXML = """
            <?import javafx.scene.control.Label?>
            <?import javafx.scene.layout.AnchorPane?>
            <AnchorPane xmlns="http://javafx.com/javafx/23.0.1"
                        xmlns:fx="http://javafx.com/fxml/1">
              <Label text="Hello"/>
            </AnchorPane>
            """;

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
        String text = onJavaFxThread(() -> {
            SceneBuilderPanel panel = new SceneBuilderPanel();
            panel.setFxmlTextAndLocation(FXML, location());
            var fxomDocument = panel.editorController().getFxomDocument();
            javafx.scene.Parent sceneGraphRoot =
                    (javafx.scene.Parent) fxomDocument.getSceneGraphRoot();
            FXOMObject label = fxomDocument.searchWithSceneGraphObject(
                    sceneGraphRoot.getChildrenUnmodifiable().get(0));
            panel.editorController().getJobManager().push(
                    new ModifyFxIdJob(label, "helloLabel", panel.editorController()));
            assertNull(panel.getErrorMessage());
            return panel.getFxmlText();
        });
        assertTrue(text.contains("AnchorPane"));
        assertTrue(text.contains("Hello"));
        assertTrue(text.contains("fx:id=\"helloLabel\""));
    }

    @Test
    void loadsWithAProjectLoaderThatCannotSeeJavaFx() throws Exception {
        String text = onJavaFxThread(() -> {
            try (URLClassLoader loader = new URLClassLoader(new URL[0], null)) {
                SceneBuilderPanel panel = new SceneBuilderPanel(
                        DesignerLibrary.forRoots(loader, List.of()));
                panel.setFxmlTextAndLocation(FXML, location());
                assertNotNull(panel.editorController().getFxomDocument(),
                        "the kit must provide the JavaFX classes");
                assertNull(panel.getErrorMessage());
                return panel.getFxmlText();
            }
        });
        assertTrue(text.contains("Hello"));
    }

    @Test
    void ignoresTheJavaFxClassesOfTheProject() throws Exception {
        URL[] kitJavaFx = {
            javafx.beans.Observable.class.getProtectionDomain().getCodeSource().getLocation(),
            Node.class.getProtectionDomain().getCodeSource().getLocation(),
            Label.class.getProtectionDomain().getCodeSource().getLocation()
        };
        try (URLClassLoader projectLoader = new URLClassLoader(kitJavaFx,
                SceneBuilderPanelTest.class.getClassLoader()) {
            @Override
            public Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("javafx.")) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        try {
                            loaded = findClass(name);
                        } catch (ClassNotFoundException ignored) {
                            // fall through to the kit
                        }
                    }
                    if (loaded != null) {
                        if (resolve) {
                            resolveClass(loaded);
                        }
                        return loaded;
                    }
                }
                return super.loadClass(name, resolve);
            }
        }) {
            assertNotSame(Label.class, projectLoader.loadClass(Label.class.getName()),
                    "the project loader must return its own JavaFX classes");
            onJavaFxThread(() -> {
                SceneBuilderPanel panel = new SceneBuilderPanel(
                        DesignerLibrary.forRoots(projectLoader, List.of()));
                panel.setFxmlTextAndLocation(FXML, location());
                var fxomDocument = panel.editorController().getFxomDocument();
                assertNotNull(fxomDocument, "the document must load with the kit JavaFX");
                assertTrue(Node.class.isAssignableFrom(fxomDocument.getSceneGraphRoot().getClass()));
                assertNull(panel.getErrorMessage());
                return null;
            });
        }
    }

    @Test
    void reportsTheReasonWhenTheFxmlCannotBeLoaded() throws Exception {
        String message = onJavaFxThread(() -> {
            SceneBuilderPanel panel = new SceneBuilderPanel();
            assertThrows(IOException.class,
                    () -> panel.setFxmlTextAndLocation("<AnchorPane><Label></AnchorPane>", location()));
            assertNull(panel.editorController().getFxomDocument());
            String reason = panel.getErrorMessage();
            assertNotNull(reason, "the designer must explain the failure");
            panel.setFxmlTextAndLocation(FXML, location());
            assertNotNull(panel.editorController().getFxomDocument());
            assertNull(panel.getErrorMessage(), "a fixed FXML must clear the message");
            return reason;
        });
        assertTrue(message.contains("Label"), "unexpected reason: " + message);
    }

    @Test
    void keepsThePreviousDocumentWhenAnEditBreaks() throws Exception {
        onJavaFxThread(() -> {
            SceneBuilderPanel panel = new SceneBuilderPanel();
            panel.setFxmlTextAndLocation(FXML, location());
            assertThrows(IOException.class,
                    () -> panel.setFxmlTextAndLocation("<AnchorPane><Label></AnchorPane>", location()));
            assertNotNull(panel.editorController().getFxomDocument(),
                    "a broken edit must not blank the designer");
            assertNull(panel.getErrorMessage());
            return null;
        });
    }

    @Test
    void describesNestedLoadFailures() {
        assertEquals("Class not found: com.example.MissingControl",
                FxmlLoadError.describe(new IOException(new javafx.fxml.LoadException(
                        new ClassNotFoundException("com.example.MissingControl")))));
        assertEquals("The element type \"Label\" must be terminated",
                FxmlLoadError.describe(new org.xml.sax.SAXParseException(
                        "The element type \"Label\" must be terminated", null, null, 1, 16)));
        assertEquals("boom", FxmlLoadError.describe(new IllegalStateException("boom")));
        assertEquals("IllegalStateException", FxmlLoadError.describe(new IllegalStateException()));
    }

    private static URL location() throws IOException {
        File file = File.createTempFile("designer-", ".fxml");
        file.deleteOnExit();
        return file.toURI().toURL();
    }

    private static <T> T onJavaFxThread(Callable<T> action) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(action.call());
            } catch (Throwable ex) {
                failure.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "Scene Builder did not finish");
        if (failure.get() instanceof Exception exception) {
            throw exception;
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        return result.get();
    }
}
