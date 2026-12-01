package controller;

import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * Helper for showing messages to the user.
 */
public final class MessageAlert {

    private MessageAlert() {
    }

    /**
     * Shows a modal error dialog.
     *
     * @param owner the owner window, may be null
     * @param text  the message to show
     */
    public static void showError(Stage owner, String text) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("Eroare");
        alert.setContentText(text);
        alert.showAndWait();
    }
}
