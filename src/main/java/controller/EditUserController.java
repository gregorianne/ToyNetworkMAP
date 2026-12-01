package controller;

import Domain.User;
import Service.UserService;
import VE.RepositoryException;
import VE.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controller of the window used to add a new user or to modify an existing one.
 */
public class EditUserController {

    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;

    private UserService userService;
    private Stage dialogStage;
    private User user;

    /**
     * Gives the controller what it needs and fills the fields.
     *
     * @param userService the user service
     * @param dialogStage the window of this controller
     * @param user        the user to modify, or null to add a new one
     */
    public void setService(UserService userService, Stage dialogStage, User user) {
        this.userService = userService;
        this.dialogStage = dialogStage;
        this.user = user;
        if (user != null) {
            usernameField.setText(user.getUsername());
            emailField.setText(user.getEmail());
            firstNameField.setText(user.getFirst_name());
            lastNameField.setText(user.getLast_name());
        }
    }

    /**
     * Saves the user (add or update) and closes the window on success.
     */
    @FXML
    private void onSave() {
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        try {
            if (user == null) {
                userService.addUser(username, email, firstName, lastName);
            } else {
                userService.updateUser(user.getId(), username, email, firstName, lastName);
            }
            dialogStage.close();
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(dialogStage, e.getMessage());
        }
    }

    /**
     * Closes the window without saving.
     */
    @FXML
    private void onCancel() {
        dialogStage.close();
    }
}
