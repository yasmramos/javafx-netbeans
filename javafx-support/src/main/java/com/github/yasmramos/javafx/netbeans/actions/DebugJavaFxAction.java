package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.project.JavaFxRunner;

/**
 * Starts the selected JavaFX project with a JDWP debug agent.
 */
public final class DebugJavaFxAction extends AbstractJavaFxAction {

    public DebugJavaFxAction() {
        super(JavaFxRunner.Mode.DEBUG);
    }
}
