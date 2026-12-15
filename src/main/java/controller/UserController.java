package controller;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Domain.Friendship;
import Domain.User;
import Service.CererePrietenieService;
import Service.FriendshipService;
import Service.RaportService;
import Service.UserService;
import VE.RepositoryException;
import VE.ValidationException;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller of the main window: users, friends of the selected user and received requests.
 */
public class UserController implements Observer {

    private final ObservableList<User> users = FXCollections.observableArrayList();

    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requests = FXCollections.observableArrayList();

    private UserService userService;
    private FriendshipService friendshipService;
    private CererePrietenieService requestService;
    private RaportService raportService;
    private Map<Integer, String> usernames = Map.of();
    private User currentUser;
    private int friendsPage = 0;
    private boolean reloadingUsers = false;
    private int pageSize;
    private int currentPage = 0;

    @FXML
    private TableView<User> friendTable;
    @FXML
    private TableColumn<User, String> friendUsernameColumn;
    @FXML
    private Button previousFriendsButton;
    @FXML
    private Button nextFriendsButton;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private TextField receiverField;
    @FXML
    private Button sendButton;
    @FXML
    private TableView<CererePrietenie> requestTable;
    @FXML
    private TableColumn<CererePrietenie, String> senderColumn;
    @FXML
    private TableColumn<CererePrietenie, String> statusColumn;
    @FXML
    private TableColumn<CererePrietenie, String> dateColumn;
    @FXML
    private Button acceptButton;
    @FXML
    private Button declineButton;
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
    @FXML
    private Button editUserButton;
    @FXML
    private Button deleteUserButton;
    @FXML
    private Button raportButton;

    /**
     * Configures the tables and the selection listeners. Called by FXMLLoader.
     */
    @FXML
    private void initialize() {
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("first_name"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("last_name"));
        userTable.setItems(users);

        friendUsernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        friendTable.setItems(friends);

        senderColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(usernames.get(cell.getValue().getFrom())));
        statusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getStatus().name()));
        dateColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getDate().format(Friendship.DISPLAY_FORMAT)));
        requestTable.setItems(requests);

        userTable.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) -> {
            if (reloadingUsers) return;
            currentUser = selected;
            friendsPage = 0;
            loadCurrentUserData();
        });
        requestTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, old, selected) -> updateAnswerButtons());
    }

    /**
     * Sets the services, subscribes to their changes and loads the data.
     *
     * @param userService       the user service
     * @param friendshipService the friendship service
     * @param requestService    the friend request service
     * @param pageSize          number of rows per page
     */
    public void setServices(UserService userService, FriendshipService friendshipService,
                            CererePrietenieService requestService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.requestService = requestService;
        this.pageSize = pageSize;
        userService.addObserver(this);
        requestService.addObserver(this);
        friendshipService.addObserver(this);
        update();
    }

    /**
     * Sets the service used by the reports window.
     *
     * @param raportService the report service
     */
    public void setRaportService(RaportService raportService) {
        this.raportService = raportService;
    }

    @Override
    public void update() {
        loadPage();
        loadCurrentUserData();
    }

    @FXML
    private void onPreviousFriends() {
        friendsPage--;
        loadCurrentUserData();
    }

    @FXML
    private void onNextFriends() {
        friendsPage++;
        loadCurrentUserData();
    }

    @FXML
    private void onSendRequest() {
        String receiverName = receiverField.getText().trim();
        if (currentUser == null || receiverName.isEmpty()) {
            MessageAlert.showError(null, "Selecteaza un user din tabel si scrie username-ul destinatarului!");
            return;
        }
        try {
            // the database finds the receiver; no list with all the users
            User receiver = userService.findByUsername(receiverName);
            requestService.sendRequest(currentUser.getId(), receiver.getId());
            receiverField.clear();
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(null, e.getMessage());
        }
    }

    @FXML
    private void onAccept() {
        answer(true);
    }

    @FXML
    private void onDecline() {
        answer(false);
    }

    private void answer(boolean approve) {
        CererePrietenie request = requestTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || request == null) return;
        try {
            requestService.respond(request.getId(), currentUser.getId(), approve);
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(null, e.getMessage());
        }
    }

    /**
     * Reloads the friends and the received requests of the current user.
     */
    private void loadCurrentUserData() {
        friends.clear();
        requests.clear();
        //! butoanele sunt gri daca nu este un user apasat
        sendButton.setDisable(currentUser == null);
        editUserButton.setDisable(currentUser == null);
        deleteUserButton.setDisable(currentUser == null);
        raportButton.setDisable(currentUser == null);
        previousFriendsButton.setDisable(true);
        nextFriendsButton.setDisable(true);
        friendsPageLabel.setText("");
        updateAnswerButtons();
        if (currentUser == null) return;

        try {
            Page<User> page = friendshipService.getFriendsPage(currentUser.getId(),
                    new Pageable(friendsPage, pageSize));
            int pageCount = Math.max(1, (page.getTotalNumberOfElements() + pageSize - 1) / pageSize);
            page.getElementsOnPage().forEach(friends::add);
            friendsPageLabel.setText("Pagina " + (friendsPage + 1) + " din " + pageCount);
            previousFriendsButton.setDisable(friendsPage == 0);
            nextFriendsButton.setDisable(friendsPage >= pageCount - 1);

            List<CererePrietenie> received = requestService.getReceivedRequests(currentUser.getId());
            // usernames only for the senders shown in the table, one findOne each
            usernames = received.stream()
                    .map(CererePrietenie::getFrom)
                    .distinct()
                    .collect(Collectors.toMap(id -> id, id -> userService.findById(id).getUsername()));
            requests.setAll(received);
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(null, e.getMessage());
        }
    }

    private void updateAnswerButtons() {
        CererePrietenie selected = requestTable.getSelectionModel().getSelectedItem();
        boolean pending = selected != null && selected.getStatus() == FriendRequestStatus.PENDING;
        acceptButton.setDisable(!pending);
        declineButton.setDisable(!pending);
    }

    /**
     * Opens the edit window for a new user.
     */
    @FXML
    private void onAddUser() {
        showEditUserDialog(null);
    }

    /**
     * Opens the edit window for the selected user.
     */
    @FXML
    private void onEditUser() {
        if (currentUser == null) {
            MessageAlert.showError(ownerStage(), "Selecteaza un user din tabel!");
            return;
        }
        showEditUserDialog(currentUser);
    }

    /**
     * Deletes the selected user after the user confirms.
     */
    @FXML
    private void onDeleteUser() {
        if (currentUser == null) {
            MessageAlert.showError(ownerStage(), "Selecteaza un user din tabel!");
            return;
        }
        if (!MessageAlert.showConfirmation(ownerStage(),
                "Sigur stergi userul " + currentUser.getUsername() + "?")) return;
        try {
            userService.deleteUser(currentUser.getId());
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(ownerStage(), e.getMessage());
        }
    }

    /**
     * Opens the modal window for adding or modifying a user.
     *
     * @param user the user to modify, or null to add a new one
     */
    private void showEditUserDialog(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/edit-user-view.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Adauga user" : "Modifica user");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(ownerStage());
            dialogStage.setScene(new Scene(loader.load()));

            EditUserController editController = loader.getController();
            editController.setService(userService, dialogStage, user);
            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showError(ownerStage(), "Fereastra de editare nu a putut fi deschisa: " + e.getMessage());
        }
    }

    /**
     * Opens the reports window for the selected user.
     */
    @FXML
    private void onRapoarte() {
        if (currentUser == null) {
            MessageAlert.showError(ownerStage(), "Selecteaza un user din tabel!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/rapoarte-view.fxml"));
            Stage raportStage = new Stage();
            raportStage.setTitle("Rapoarte - " + currentUser.getUsername());
            raportStage.initModality(Modality.WINDOW_MODAL);
            raportStage.initOwner(ownerStage());
            raportStage.setScene(new Scene(loader.load()));

            RaportController raportController = loader.getController();
            raportController.setService(raportService, currentUser, raportStage);
            raportStage.show();
        } catch (IOException e) {
            MessageAlert.showError(ownerStage(), "Fereastra de rapoarte nu a putut fi deschisa: " + e.getMessage());
        }
    }

    private Stage ownerStage() {
        return (Stage) userTable.getScene().getWindow();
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

            reloadingUsers = true;
            users.clear();
            page.getElementsOnPage().forEach(users::add);
            userTable.getSelectionModel().clearSelection();
            if (users.contains(currentUser)) {
                userTable.getSelectionModel().select(currentUser);
                // take the fresh object, so an edited user does not keep its old data
                currentUser = userTable.getSelectionModel().getSelectedItem();
            } else {
                currentUser = null;
            }
            reloadingUsers = false;

            pageLabel.setText("Pagina " + (currentPage + 1) + " din " + pageCount);
            previousButton.setDisable(currentPage == 0);
            nextButton.setDisable(currentPage >= pageCount - 1);
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(null, e.getMessage());
        }
    }
}
