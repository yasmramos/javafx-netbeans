module {{moduleName}} {
    requires javafx.controls;
{{#fxml}}
    requires javafx.fxml;

    opens {{package}} to javafx.fxml;
{{/fxml}}
    exports {{package}};
}
