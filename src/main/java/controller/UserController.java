package controller;

import Domain.User;
import Service.UserService;
import VE.RepositoryException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import util.paging.Page;
import util.paging.Pageable;

/**
 * Controller of the main window: shows the users page by page.
 */
public class UserController {

    private final ObservableList<User> users = FXCollections.observableArrayList();

    private UserService userService;
    private int pageSize;
    private int currentPage = 0;

    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> emailColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;
    @FXML
    private Label pageLabel;

    /**
     * Binds the columns to the User getters. Called by FXMLLoader.
     */
    @FXML
    private void initialize() {
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("first_name"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("last_name"));
        userTable.setItems(users);
    }

    /**
     * Sets the service and loads the first page.
     *
     * @param userService the user service
     * @param pageSize    number of users per page
     */
    public void setService(UserService userService, int pageSize) {
        this.userService = userService;
        this.pageSize = pageSize;
        loadPage();
    }

    @FXML
    private void onPrevious() {
        currentPage--;
        loadPage();
    }

    @FXML
    private void onNext() {
        currentPage++;
        loadPage();
    }

    /**
     * Reloads the current page and updates the label and the buttons.
     */
    private void loadPage() {
        try {
            Page<User> page = userService.getUsersPage(new Pageable(currentPage, pageSize));
            int pageCount = Math.max(1, (page.getTotalNumberOfElements() + pageSize - 1) / pageSize);

            // the current page can disappear if users were deleted meanwhile
            if (currentPage >= pageCount) {
                currentPage = pageCount - 1;
                page = userService.getUsersPage(new Pageable(currentPage, pageSize));
            }

            users.clear();
            page.getElementsOnPage().forEach(users::add);

            pageLabel.setText("Pagina " + (currentPage + 1) + " din " + pageCount);
            previousButton.setDisable(currentPage == 0);
            nextButton.setDisable(currentPage >= pageCount - 1);
        } catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(null, e.getMessage());
        }
    }
}
