package com.github.yasmramos.javafx.netbeans.designer;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oracle.javafx.scenebuilder.kit.library.BuiltinLibrary;
import com.oracle.javafx.scenebuilder.kit.library.Library;
import com.oracle.javafx.scenebuilder.kit.library.LibraryItem;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DesignerLibraryTest {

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
    void fallsBackToBuiltinWithoutProjectFile() {
        assertSame(BuiltinLibrary.getLibrary(), DesignerLibrary.forFile(null));
    }
}
