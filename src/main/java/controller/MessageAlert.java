package controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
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

    /**
     * Shows a modal information dialog.
     *
     * @param owner the owner window, may be null
     * @param text  the message to show
     */
    public static void showInfo(Stage owner, String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(owner);
        alert.setTitle("Info");
        alert.setHeaderText(null);
        alert.setContentText(text);
        alert.showAndWait();
    }

    /**
     * Shows a modal confirmation dialog with OK and Cancel.
     *
     * @param owner the owner window, may be null
     * @param text  the question to ask
     * @return true if the user pressed OK
     */
    public static boolean showConfirmation(Stage owner, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(owner);
        alert.setTitle("Confirmare");
        alert.setHeaderText(null);
        alert.setContentText(text);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}
