package com.github.yasmramos.javafx.netbeans.wizard;

import com.github.yasmramos.javafx.netbeans.generator.FxmlDocumentValidator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.openide.util.ChangeSupport;
import org.openide.util.NbBundle;

/**
 * Visual panel of the New JavaFX FXML Document wizard.
 */
final class FxmlDocumentPanel extends JPanel {

    private final JTextField rootField = new JTextField(26);
    private final JTextField packageField = new JTextField(26);
    private final JTextField classNameField = new JTextField(26);
    private final JTextArea errors = new JTextArea(3, 40);
    private final ChangeSupport changeSupport = new ChangeSupport(this);

    private Path initialRoot;
    private String initialPackage;

    FxmlDocumentPanel(Path initialRoot, String initialPackage) {
        super(new BorderLayout(0, 8));
        this.initialRoot = initialRoot;
        this.initialPackage = initialPackage;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(createForm(), BorderLayout.NORTH);
        add(createErrors(), BorderLayout.CENTER);
        wireListeners();
        loadDefaults();
        SwingUtilities.invokeLater(classNameField::requestFocusInWindow);
    }

    private JPanel createForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder(
                NbBundle.getMessage(FxmlDocumentPanel.class, "TITLE_FxmlDocument")));

        GridBagConstraints gbc = grid();
        addRow(form, gbc, 0, "LBL_ProjectRoot", rootWithBrowse());
        addRow(form, gbc, 1, "LBL_FxmlPackage", packageField);
        addRow(form, gbc, 2, "LBL_ClassName", classNameField);

        gbc.gridx = 1;
        gbc.gridy = 3;
        JLabel info = new JLabel(NbBundle.getMessage(FxmlDocumentPanel.class, "LBL_FxmlInfo"));
        info.setForeground(new Color(0x555555));
        form.add(info, gbc);
        return form;
    }

    private JScrollPane createErrors() {
        errors.setEditable(false);
        errors.setLineWrap(true);
        errors.setWrapStyleWord(true);
        errors.setOpaque(false);
        errors.setForeground(new Color(0xB00020));
        JScrollPane scroll = new JScrollPane(errors);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(100, 60));
        return scroll;
    }

    private JPanel rootWithBrowse() {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.add(rootField, BorderLayout.CENTER);
        JButton browse = new JButton(NbBundle.getMessage(FxmlDocumentPanel.class, "LBL_FxmlBrowse"));
        browse.addActionListener(event -> browse());
        row.add(browse, BorderLayout.EAST);
        return row;
    }

    private static GridBagConstraints grid() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelKey,
            java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(NbBundle.getMessage(FxmlDocumentPanel.class, labelKey)), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(component, gbc);
    }

    private void wireListeners() {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                changeSupport.fireChange();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                changeSupport.fireChange();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                changeSupport.fireChange();
            }
        };
        rootField.getDocument().addDocumentListener(listener);
        packageField.getDocument().addDocumentListener(listener);
        classNameField.getDocument().addDocumentListener(listener);
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(NbBundle.getMessage(FxmlDocumentPanel.class, "TITLE_ChooseProjectFolder"));
        Path current = selectedRoot();
        if (current != null && current.toFile().isDirectory()) {
            chooser.setCurrentDirectory(current.toFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            rootField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void loadDefaults() {
        rootField.setText(initialRoot == null ? "" : initialRoot.toString());
        packageField.setText(initialPackage == null ? "" : initialPackage);
        classNameField.setText("LoginView");
    }

    void load(Path root, String packageName, String className) {
        rootField.setText(root == null ? "" : root.toString());
        packageField.setText(packageName == null ? "" : packageName);
        classNameField.setText(className == null ? "" : className);
    }

    Path selectedRoot() {
        String text = rootField.getText() == null ? "" : rootField.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Path.of(text);
        } catch (InvalidPathException ex) {
            return null;
        }
    }

    String packageName() {
        return packageField.getText() == null ? "" : packageField.getText().trim();
    }

    String className() {
        return classNameField.getText() == null ? "" : classNameField.getText().trim();
    }

    List<String> validationErrors() {
        Path root = selectedRoot();
        if (root == null) {
            return List.of(NbBundle.getMessage(FxmlDocumentPanel.class, "ERR_FxmlRoot"));
        }
        return FxmlDocumentValidator.validate(root, packageName(), className());
    }

    void showErrors(List<String> messages) {
        errors.setText(messages.isEmpty() ? " " : String.join("\n", messages));
    }

    void addChangeListener(ChangeListener listener) {
        changeSupport.addChangeListener(listener);
    }

    void removeChangeListener(ChangeListener listener) {
        changeSupport.removeChangeListener(listener);
    }
}
