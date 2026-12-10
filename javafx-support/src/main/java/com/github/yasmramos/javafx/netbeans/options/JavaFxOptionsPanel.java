package com.github.yasmramos.javafx.netbeans.options;

import com.github.yasmramos.javafx.netbeans.generator.BuildSystem;
import com.github.yasmramos.javafx.netbeans.generator.JavaFxTemplate;
import com.github.yasmramos.javafx.netbeans.generator.Naming;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.openide.util.NbBundle;

/**
 * Options panel with the defaults applied to newly generated projects.
 */
final class JavaFxOptionsPanel extends JPanel {

    private static final List<Integer> JAVA_VERSIONS = List.of(17, 21, 22, 23, 24, 25);

    private final JComboBox<Integer> javaVersion = new JComboBox<>(JAVA_VERSIONS.toArray(Integer[]::new));
    private final JTextField javaFxVersion = new JTextField(12);
    private final JTextField mavenExecutable = new JTextField(20);
    private final JTextField antExecutable = new JTextField(20);
    private final JComboBox<BuildSystem> buildSystem = new JComboBox<>(BuildSystem.values());
    private final JComboBox<JavaFxTemplate> template = new JComboBox<>(JavaFxTemplate.values());
    private final JCheckBox modular = new JCheckBox();

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private boolean loading;

    JavaFxOptionsPanel() {
        super(new GridBagLayout());
        modular.setText(NbBundle.getMessage(JavaFxOptionsPanel.class, "Options_Modular"));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));

        javaVersion.addActionListener(event -> modified());
        buildSystem.addActionListener(event -> modified());
        template.addActionListener(event -> modified());
        modular.addActionListener(event -> modified());
        DocumentListener documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                modified();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                modified();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                modified();
            }
        };
        javaFxVersion.getDocument().addDocumentListener(documentListener);
        mavenExecutable.getDocument().addDocumentListener(documentListener);
        antExecutable.getDocument().addDocumentListener(documentListener);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(gbc, 0, "Options_BuildSystem", buildSystem);
        addRow(gbc, 1, "Options_JavaVersion", javaVersion);
        addRow(gbc, 2, "Options_JavaFxVersion", javaFxVersion);
        addRow(gbc, 3, "Options_MavenExecutable", mavenExecutable);
        addRow(gbc, 4, "Options_AntExecutable", antExecutable);
        addRow(gbc, 5, "Options_Template", template);

        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        add(modular, gbc);

        gbc.gridy = 7;
        gbc.weighty = 1;
        add(new JLabel(), gbc);

        load();
    }

    private void addRow(GridBagConstraints gbc, int row, String labelKey, java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        add(new JLabel(NbBundle.getMessage(JavaFxOptionsPanel.class, labelKey)), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        add(component, gbc);
    }

    void load() {
        loading = true;
        try {
            javaVersion.setSelectedItem(JavaFxSettings.javaVersion());
            javaFxVersion.setText(JavaFxSettings.javaFxVersion());
            mavenExecutable.setText(JavaFxSettings.mavenExecutable());
            antExecutable.setText(JavaFxSettings.antExecutable());
            buildSystem.setSelectedItem(JavaFxSettings.buildSystem());
            template.setSelectedItem(JavaFxSettings.template());
            modular.setSelected(JavaFxSettings.modular());
        } finally {
            loading = false;
        }
    }

    private void modified() {
        if (!loading) {
            changes.firePropertyChange("modified", false, true);
        }
    }

    public void addPropertyChangeListener(String name, PropertyChangeListener listener) {
        changes.addPropertyChangeListener(name, listener);
    }

    public void removePropertyChangeListener(String name, PropertyChangeListener listener) {
        changes.removePropertyChangeListener(name, listener);
    }

    void store() {
        Integer selected = (Integer) javaVersion.getSelectedItem();
        JavaFxSettings.setJavaVersion(selected == null ? 21 : selected);
        String version = javaFxVersion.getText() == null ? "" : javaFxVersion.getText().trim();
        JavaFxSettings.setJavaFxVersion(version.isEmpty() ? Naming.DEFAULT_JAVAFX_VERSION : version);
        String maven = mavenExecutable.getText() == null ? "" : mavenExecutable.getText().trim();
        JavaFxSettings.setMavenExecutable(maven.isEmpty() ? "mvn" : maven);
        String ant = antExecutable.getText() == null ? "" : antExecutable.getText().trim();
        JavaFxSettings.setAntExecutable(ant.isEmpty() ? "ant" : ant);
        BuildSystem selectedBuildSystem = (BuildSystem) buildSystem.getSelectedItem();
        JavaFxSettings.setBuildSystem(selectedBuildSystem == null ? BuildSystem.MAVEN : selectedBuildSystem);
        JavaFxTemplate selectedTemplate = (JavaFxTemplate) template.getSelectedItem();
        JavaFxSettings.setTemplate(selectedTemplate == null ? JavaFxTemplate.FXML : selectedTemplate);
        JavaFxSettings.setModular(modular.isSelected());
    }

    boolean isChanged() {
        Integer selected = (Integer) javaVersion.getSelectedItem();
        BuildSystem selectedBuildSystem = (BuildSystem) buildSystem.getSelectedItem();
        JavaFxTemplate selectedTemplate = (JavaFxTemplate) template.getSelectedItem();
        String version = javaFxVersion.getText() == null ? "" : javaFxVersion.getText().trim();
        String maven = mavenExecutable.getText() == null ? "" : mavenExecutable.getText().trim();
        String ant = antExecutable.getText() == null ? "" : antExecutable.getText().trim();
        return (selected == null ? 21 : selected) != JavaFxSettings.javaVersion()
                || !version.equals(JavaFxSettings.javaFxVersion())
                || !maven.equals(JavaFxSettings.mavenExecutable())
                || !ant.equals(JavaFxSettings.antExecutable())
                || (selectedBuildSystem == null ? BuildSystem.MAVEN : selectedBuildSystem)
                        != JavaFxSettings.buildSystem()
                || selectedTemplate != JavaFxSettings.template()
                || modular.isSelected() != JavaFxSettings.modular();
    }

    boolean isValidInput() {
        String version = javaFxVersion.getText() == null ? "" : javaFxVersion.getText().trim();
        String maven = mavenExecutable.getText() == null ? "" : mavenExecutable.getText().trim();
        String ant = antExecutable.getText() == null ? "" : antExecutable.getText().trim();
        BuildSystem selectedBuildSystem = (BuildSystem) buildSystem.getSelectedItem();
        boolean mavenRequired = selectedBuildSystem == null || selectedBuildSystem == BuildSystem.MAVEN;
        boolean antRequired = selectedBuildSystem == BuildSystem.ANT;
        return (!mavenRequired || !maven.isEmpty()) && (!antRequired || !ant.isEmpty())
                && version.matches("[0-9]+(\\.[0-9]+)*");
    }
}
