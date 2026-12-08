package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.project.JavaFxRunner;

/**
 * Runs the selected JavaFX project.
 */
public final class RunJavaFxAction extends AbstractJavaFxAction {

    public RunJavaFxAction() {
        super(JavaFxRunner.Mode.RUN);
    }
}
