package com.github.yasmramos.javafx.netbeans.project;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.netbeans.api.project.Project;
import org.netbeans.spi.project.ui.support.ProjectCustomizer;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.util.NbBundle;

/**
 * Project properties panel for the JavaFX run and debug settings.
 */
final class JavaFxProjectCustomizerPanel extends JPanel {

    private final Path projectRoot;
    private final ProjectCustomizer.Category category;

    private final JTextField mainClass = new JTextField(30);
    private final JTextArea vmArgs = new JTextArea(3, 40);
    private final JTextArea programArgs = new JTextArea(3, 40);
    private final JTextField workingDirectory = new JTextField(30);
    private final JTextField debugPort = new JTextField(6);
    private final JLabel detected = new JLabel();
    private final JLabel error = new JLabel(" ");

    JavaFxProjectCustomizerPanel(Project project, ProjectCustomizer.Category category) {
        super(new GridBagLayout());
        this.projectRoot = projectRoot(project);
        this.category = category;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        mainClass.setToolTipText(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                "ProjectCustomizer_MainClassHint"));
        workingDirectory.setToolTipText(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                "ProjectCustomizer_WorkingDirectoryHint"));
        detected.setForeground(new Color(0x555555));
        error.setForeground(new Color(0xB00020));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(gbc, 0, "ProjectCustomizer_MainClass", mainClassRow());
        addRow(gbc, 1, "ProjectCustomizer_VmArgs", scroll(vmArgs));
        addRow(gbc, 2, "ProjectCustomizer_ProgramArgs", scroll(programArgs));
        addRow(gbc, 3, "ProjectCustomizer_WorkingDirectory", workingDirectory);
        addRow(gbc, 4, "ProjectCustomizer_DebugPort", debugPort);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        add(detected, gbc);

        gbc.gridy = 6;
        add(error, gbc);

        gbc.gridy = 7;
        gbc.weighty = 1;
        add(new JLabel(), gbc);

        debugPort.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                validatePort();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                validatePort();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                validatePort();
            }
        });

        load();
        validatePort();
    }

    void save() {
        if (projectRoot == null || !validatePort()) {
            return;
        }
        try {
            JavaFxProjectSettings.save(projectRoot, currentSettings());
            error.setText(" ");
        } catch (IOException ex) {
            error.setText(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                    "ProjectCustomizer_SaveFailed", ex.getMessage()));
        }
    }

    private JPanel mainClassRow() {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.add(mainClass, BorderLayout.CENTER);
        JButton detect = new JButton(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                "ProjectCustomizer_Detect"));
        detect.addActionListener(event -> detect());
        row.add(detect, BorderLayout.EAST);
        return row;
    }

    private static JScrollPane scroll(JTextArea area) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(300, 60));
        return scroll;
    }

    private void addRow(GridBagConstraints gbc, int row, String labelKey, java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        add(new JLabel(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class, labelKey)), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        add(component, gbc);
    }

    private void load() {
        if (projectRoot == null) {
            return;
        }
        JavaFxProjectSettings.Settings settings = JavaFxProjectSettings.load(projectRoot);
        mainClass.setText(settings.mainClass());
        vmArgs.setText(settings.vmArgs());
        programArgs.setText(settings.programArgs());
        workingDirectory.setText(settings.workingDirectory());
        debugPort.setText(Integer.toString(settings.debugPort()));
        updateDetected(JavaFxProjectDetector.inspect(projectRoot));
    }

    private void detect() {
        if (projectRoot == null) {
            return;
        }
        JavaFxProjectDetector.ProjectInfo info = JavaFxProjectDetector.inspect(projectRoot);
        if (!info.mainClass().isBlank()) {
            mainClass.setText(info.mainClass());
        }
        updateDetected(info);
    }

    private boolean validatePort() {
        try {
            int port = Integer.parseInt(debugPort.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("out of range");
            }
            error.setText(" ");
            if (category != null) {
                category.setErrorMessage(null);
                category.setValid(true);
            }
            return true;
        } catch (NumberFormatException ex) {
            String message = NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                    "ProjectCustomizer_InvalidPort");
            error.setText(message);
            if (category != null) {
                category.setErrorMessage(message);
                category.setValid(false);
            }
            return false;
        }
    }

    private void updateDetected(JavaFxProjectDetector.ProjectInfo info) {
        if (info.javaFxVersion().isBlank()) {
            detected.setText(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                    "ProjectCustomizer_NoVersion"));
        } else {
            detected.setText(NbBundle.getMessage(JavaFxProjectCustomizerPanel.class,
                    "ProjectCustomizer_Detected", info.javaFxVersion()));
        }
    }

    private JavaFxProjectSettings.Settings currentSettings() {
        int port = 5005;
        try {
            int parsed = Integer.parseInt(debugPort.getText().trim());
            if (parsed >= 1 && parsed <= 65535) {
                port = parsed;
            }
        } catch (NumberFormatException ex) {
            // Keep the default port when the field is not a number.
        }
        return new JavaFxProjectSettings.Settings(
                mainClass.getText(),
                vmArgs.getText(),
                programArgs.getText(),
                workingDirectory.getText(),
                port);
    }

    private static Path projectRoot(Project project) {
        if (project == null) {
            return null;
        }
        FileObject directory = project.getProjectDirectory();
        File file = FileUtil.toFile(directory);
        return file == null ? null : file.toPath();
    }
}
