package com.github.yasmramos.javafx.netbeans.actions;

import com.github.yasmramos.javafx.netbeans.project.JavaFxProjectDetector;
import com.github.yasmramos.javafx.netbeans.project.JavaFxRunner;
import java.nio.file.Path;
import javax.swing.SwingUtilities;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.nodes.Node;
import org.openide.util.HelpCtx;
import org.openide.util.NbBundle;
import org.openide.util.actions.NodeAction;

/**
 * Shared implementation of the Run and Debug JavaFX project actions.
 */
abstract class AbstractJavaFxAction extends NodeAction {

    private final JavaFxRunner.Mode mode;

    AbstractJavaFxAction(JavaFxRunner.Mode mode) {
        this.mode = mode;
    }

    @Override
    protected void performAction(Node[] nodes) {
        Path root = ProjectNodes.singleRoot(nodes);
        if (root == null) {
            return;
        }
        try {
            JavaFxRunner.run(root, mode);
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            SwingUtilities.invokeLater(() -> DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                    NbBundle.getMessage(AbstractJavaFxAction.class, "MSG_RunFailed", message),
                    NotifyDescriptor.ERROR_MESSAGE)));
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
        String key = mode == JavaFxRunner.Mode.RUN ? "CTL_RunJavaFxAction" : "CTL_DebugJavaFxAction";
        return NbBundle.getMessage(getClass(), key);
    }

    @Override
    public HelpCtx getHelpCtx() {
        return HelpCtx.DEFAULT_HELP;
    }
}
