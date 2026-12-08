package {{package}};

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class {{controller}} {

    @FXML
    private Label messageLabel;

    @FXML
    private void onAction() {
        messageLabel.setText("Hello from {{title}}!");
    }
}
