package com.github.yasmramos.javafx.netbeans.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oracle.javafx.scenebuilder.kit.library.BuiltinLibrary;
import com.oracle.javafx.scenebuilder.kit.library.Library;
import com.oracle.javafx.scenebuilder.kit.library.LibraryItem;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DesignerLibraryTest {

    @TempDir
    Path tempDir;

    @Test
    void discoversProjectControlsAndKeepsBuiltins() throws Exception {
        Path testClasses = Path.of(DesignerTestControl.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());

        Library library = DesignerLibrary.forRoots(DesignerTestControl.class.getClassLoader(),
                List.of(testClasses));

        assertTrue(library.getItems().stream()
                        .anyMatch(item -> "Button".equals(item.getName())
                                && !DesignerLibrary.CUSTOM_SECTION.equals(item.getSection())),
                "built-in controls must remain available");
        Optional<LibraryItem> custom = library.getItems().stream()
                .filter(item -> "DesignerTestControl".equals(item.getName()))
                .findFirst();
        assertTrue(custom.isPresent(), "project control was not discovered");
        assertTrue(DesignerLibrary.CUSTOM_SECTION.equals(custom.get().getSection()));
        assertTrue(custom.get().getFxmlText().contains("DesignerTestControl"));
        assertSame(library, custom.get().getLibrary());
    }

    @Test
    void discoversControlsInsideClasspathJars() throws Exception {
        Path source = tempDir.resolve("src/com/example/jarcontrol/JarWidget.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, """
                package com.example.jarcontrol;
                public class JarWidget extends javafx.scene.control.Label {
                    public JarWidget() {
                        setText("Jar");
                    }
                }
                """);
        Path classes = tempDir.resolve("classes");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "tests require a JDK");
        assertEquals(0, compiler.run(null, null, null,
                "-classpath", System.getProperty("java.class.path"),
                "-d", classes.toString(), source.toString()),
                "test control compilation failed");

        Path jar = tempDir.resolve("custom-controls.jar");
        try (OutputStream out = Files.newOutputStream(jar);
                JarOutputStream jarOut = new JarOutputStream(out)) {
            jarOut.putNextEntry(new JarEntry("com/example/jarcontrol/JarWidget.class"));
            Files.copy(classes.resolve("com/example/jarcontrol/JarWidget.class"), jarOut);
            jarOut.closeEntry();
        }

        try (URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()},
                DesignerLibraryTest.class.getClassLoader())) {
            Library library = DesignerLibrary.forRoots(loader, List.of(jar));
            Optional<LibraryItem> custom = library.getItems().stream()
                    .filter(item -> "JarWidget".equals(item.getName()))
                    .findFirst();
            assertTrue(custom.isPresent(), "jar control was not discovered");
            assertEquals(DesignerLibrary.CUSTOM_SECTION, custom.get().getSection());
            assertTrue(custom.get().getFxmlText().contains("com.example.jarcontrol.JarWidget"));
        }
    }

    @Test
    void fallsBackToBuiltinWithoutProjectFile() {
        assertSame(BuiltinLibrary.getLibrary(), DesignerLibrary.forFile(null));
    }
}
