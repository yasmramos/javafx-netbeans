package com.github.yasmramos.javafx.netbeans.wizard;

import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import com.github.yasmramos.javafx.netbeans.generator.JavaFxProjectSpec;
import com.github.yasmramos.javafx.netbeans.generator.JavaFxTemplate;
import com.github.yasmramos.javafx.netbeans.generator.Naming;
import com.github.yasmramos.javafx.netbeans.generator.ProjectSpecValidator;
import com.github.yasmramos.javafx.netbeans.options.JavaFxSettings;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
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
import org.netbeans.spi.project.ui.support.ProjectChooser;
import org.openide.util.ChangeSupport;
import org.openide.util.NbBundle;

/**
 * Visual panel of the New JavaFX Project wizard.
 */
final class JavaFxProjectPanel extends JPanel {

    private static final List<Integer> JAVA_VERSIONS = List.of(17, 21, 22, 23, 24, 25);

    private final JTextField nameField = new JTextField(26);
    private final JTextField locationField = new JTextField(26);
    private final JTextField groupField = new JTextField(26);
    private final JTextField artifactField = new JTextField(26);
    private final JTextField versionField = new JTextField(26);
    private final JTextField packageField = new JTextField(26);
    private final JComboBox<Integer> javaVersion = new JComboBox<>(JAVA_VERSIONS.toArray(Integer[]::new));
    private final JTextField javaFxVersionField = new JTextField(12);
    private final JComboBox<BuildSystem> buildSystem = new JComboBox<>(BuildSystem.values());
    private final JComboBox<JavaFxTemplate> template = new JComboBox<>(JavaFxTemplate.values());
    private final JCheckBox modular = new JCheckBox();
    private final JLabel templateDescription = new JLabel();
    private final JTextArea errors = new JTextArea(3, 40);

    private final ChangeSupport changeSupport = new ChangeSupport(this);
    private boolean updating;
    private String lastAutoArtifact = "";
    private String lastAutoPackage = "";

    JavaFxProjectPanel() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(createForm(), BorderLayout.NORTH);
        add(createOptions(), BorderLayout.CENTER);
        add(createErrors(), BorderLayout.SOUTH);
        wireListeners();
        loadDefaults();
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    private JPanel createForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder(
                NbBundle.getMessage(JavaFxProjectPanel.class, "TITLE_Project")));

        GridBagConstraints gbc = grid();
        addRow(form, gbc, 0, "LBL_ProjectName", nameField);
        addRow(form, gbc, 1, "LBL_Location", locationWithBrowse());
        addRow(form, gbc, 2, "LBL_GroupId", groupField);
        addRow(form, gbc, 3, "LBL_ArtifactId", artifactField);
        addRow(form, gbc, 4, "LBL_Version", versionField);
        addRow(form, gbc, 5, "LBL_Package", packageField);
        return form;
    }

    private JPanel createOptions() {
        JPanel options = new JPanel(new GridBagLayout());
        options.setBorder(BorderFactory.createTitledBorder(
                NbBundle.getMessage(JavaFxProjectPanel.class, "TITLE_Options")));

        GridBagConstraints gbc = grid();
        addRow(options, gbc, 0, "LBL_BuildSystem", buildSystem);
        addRow(options, gbc, 1, "LBL_JavaVersion", javaVersion);
        addRow(options, gbc, 2, "LBL_JavaFxVersion", javaFxVersionField);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        options.add(new JLabel(NbBundle.getMessage(JavaFxProjectPanel.class, "LBL_Template")), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        options.add(template, gbc);

        gbc.gridx = 1;
        gbc.gridy = 4;
        templateDescription.setForeground(new Color(0x555555));
        options.add(templateDescription, gbc);

        modular.setText(NbBundle.getMessage(JavaFxProjectPanel.class, "LBL_Modular"));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        options.add(modular, gbc);
        return options;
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

    private JPanel locationWithBrowse() {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.add(locationField, BorderLayout.CENTER);
        JButton browse = new JButton(NbBundle.getMessage(JavaFxProjectPanel.class, "LBL_Browse"));
        browse.addActionListener(this::browse);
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
        panel.add(new JLabel(NbBundle.getMessage(JavaFxProjectPanel.class, labelKey)), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(component, gbc);
    }

    private void wireListeners() {
        DocumentListener documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                textChanged(event);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                textChanged(event);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                textChanged(event);
            }
        };
        nameField.getDocument().addDocumentListener(documentListener);
        locationField.getDocument().addDocumentListener(documentListener);
        groupField.getDocument().addDocumentListener(documentListener);
        artifactField.getDocument().addDocumentListener(documentListener);
        versionField.getDocument().addDocumentListener(documentListener);
        packageField.getDocument().addDocumentListener(documentListener);
        javaFxVersionField.getDocument().addDocumentListener(documentListener);

        javaVersion.addActionListener(event -> fireChange());
        buildSystem.addActionListener(event -> fireChange());
        template.addActionListener(event -> {
            updateTemplateDescription();
            fireChange();
        });
        modular.addActionListener(event -> fireChange());
        updateTemplateDescription();
    }

    private void textChanged(DocumentEvent event) {
        if (updating) {
            return;
        }
        if (event.getDocument() == nameField.getDocument()) {
            updateDerivedFields();
        }
        fireChange();
    }

    private void updateDerivedFields() {
        String name = nameField.getText();
        String artifact = Naming.defaultArtifactId(name);
        if (artifactField.getText().isEmpty() || artifactField.getText().equals(lastAutoArtifact)) {
            setText(artifactField, artifact);
        }
        lastAutoArtifact = artifact;

        String packageName = Naming.defaultPackage(name);
        if (packageField.getText().isEmpty() || packageField.getText().equals(lastAutoPackage)) {
            setText(packageField, packageName);
        }
        lastAutoPackage = packageName;
    }

    private void setText(JTextField field, String value) {
        boolean previous = updating;
        updating = true;
        try {
            field.setText(value);
        } finally {
            updating = previous;
        }
    }

    private void browse(ActionEvent event) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(NbBundle.getMessage(JavaFxProjectPanel.class, "TITLE_ChooseLocation"));
        Path current = selectedLocation();
        if (current != null && current.toFile().isDirectory()) {
            chooser.setCurrentDirectory(current.toFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            setText(locationField, chooser.getSelectedFile().getAbsolutePath());
            fireChange();
        }
    }

    private void updateTemplateDescription() {
        JavaFxTemplate selected = (JavaFxTemplate) template.getSelectedItem();
        templateDescription.setText(selected == null ? "" : selected.description());
    }

    void loadDefaults() {
        updating = true;
        try {
            nameField.setText("JavaFXApp");
            locationField.setText(defaultLocation().toString());
            groupField.setText(Naming.DEFAULT_GROUP_ID);
            versionField.setText(Naming.DEFAULT_VERSION);
            javaVersion.setSelectedItem(JavaFxSettings.javaVersion());
            javaFxVersionField.setText(JavaFxSettings.javaFxVersion());
            buildSystem.setSelectedItem(JavaFxSettings.buildSystem());
            template.setSelectedItem(JavaFxSettings.template());
            modular.setSelected(JavaFxSettings.modular());
            lastAutoArtifact = Naming.defaultArtifactId(nameField.getText());
            lastAutoPackage = Naming.defaultPackage(nameField.getText());
            artifactField.setText(lastAutoArtifact);
            packageField.setText(lastAutoPackage);
            updateTemplateDescription();
        } finally {
            updating = false;
        }
    }

    void load(JavaFxProjectSpec spec, Path location) {
        updating = true;
        try {
            nameField.setText(spec.name());
            locationField.setText(location.toString());
            groupField.setText(spec.groupId());
            artifactField.setText(spec.artifactId());
            versionField.setText(spec.version());
            packageField.setText(spec.packageName());
            javaVersion.setSelectedItem(spec.javaVersion());
            javaFxVersionField.setText(spec.javaFxVersion());
            buildSystem.setSelectedItem(spec.buildSystem());
            template.setSelectedItem(spec.template());
            modular.setSelected(spec.modular());
            lastAutoArtifact = spec.artifactId();
            lastAutoPackage = spec.packageName();
            updateTemplateDescription();
        } finally {
            updating = false;
        }
    }

    private static Path defaultLocation() {
        Path last = JavaFxSettings.lastLocation();
        if (last != null) {
            return last;
        }
        try {
            java.io.File folder = ProjectChooser.getProjectsFolder();
            if (folder != null) {
                return folder.toPath();
            }
        } catch (RuntimeException ex) {
            // Fall through to the user home directory.
        }
        return Path.of(System.getProperty("user.home"), "NetBeansProjects");
    }

    Path selectedLocation() {
        String text = locationField.getText() == null ? "" : locationField.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Path.of(text);
        } catch (InvalidPathException ex) {
            return null;
        }
    }

    JavaFxProjectSpec spec() {
        Integer selectedJava = (Integer) javaVersion.getSelectedItem();
        BuildSystem selectedBuildSystem = (BuildSystem) buildSystem.getSelectedItem();
        JavaFxTemplate selectedTemplate = (JavaFxTemplate) template.getSelectedItem();
        return new JavaFxProjectSpec(
                nameField.getText() == null ? "" : nameField.getText().trim(),
                groupField.getText() == null ? "" : groupField.getText().trim(),
                artifactField.getText() == null ? "" : artifactField.getText().trim(),
                versionField.getText() == null ? "" : versionField.getText().trim(),
                packageField.getText() == null ? "" : packageField.getText().trim(),
                selectedJava == null ? 21 : selectedJava,
                javaFxVersionField.getText() == null ? "" : javaFxVersionField.getText().trim(),
                selectedTemplate == null ? JavaFxTemplate.FXML : selectedTemplate,
                modular.isSelected(),
                selectedBuildSystem == null ? BuildSystem.MAVEN : selectedBuildSystem);
    }

    List<String> validationErrors() {
        Path location = selectedLocation();
        if (location == null) {
            return List.of(NbBundle.getMessage(JavaFxProjectPanel.class, "ERR_Location"));
        }
        return ProjectSpecValidator.validate(spec(), location);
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

    private void fireChange() {
        changeSupport.fireChange();
    }
}
