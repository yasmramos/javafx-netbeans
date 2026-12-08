package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.project.JavaFxProjectDetector;
import com.github.yasmramos.javafx.netbeans.project.JavaFxRunner;
import java.nio.file.Path;
import org.openide.nodes.Node;
import org.openide.util.HelpCtx;
import org.openide.util.NbBundle;
import org.openide.util.actions.NodeAction;

/**
 * Stops the JavaFX application started for the selected project.
 */
public final class StopJavaFxAction extends NodeAction {

    @Override
    protected void performAction(Node[] nodes) {
        Path root = ProjectNodes.singleRoot(nodes);
        if (root != null) {
            JavaFxRunner.stop(root);
        }
    }

    @Override
    protected boolean asynchronous() {
        return true;
    }

    @Override
    protected boolean enable(Node[] nodes) {
        Path root = ProjectNodes.singleRoot(nodes);
        return root != null && JavaFxProjectDetector.isJavaFxProject(root);
    }

    @Override
    public String getName() {
        return NbBundle.getMessage(StopJavaFxAction.class, "CTL_StopJavaFxAction");
    }

    @Override
    public HelpCtx getHelpCtx() {
        return HelpCtx.DEFAULT_HELP;
    }
}
