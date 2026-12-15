package app;

import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Factory.RepositoryFactory;
import Repositories.CererePrietenieRepository;
import Repositories.RepoInterface;
import Service.CererePrietenieService;
import Service.FriendshipService;
import Service.RaportService;
import Service.UserService;
import VE.FriendshipValidator;
import VE.RepositoryException;
import VE.UserValidator;
import VE.ValidationException;
import VE.Validator;
import controller.MessageAlert;
import controller.UserController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Entry point of the application: builds the services and opens the main window.
 */
public class StartApplication extends Application {

    /**
     * Launches the JavaFX application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Builds the service, loads the main view and shows it.
     *
     * @param stage the primary stage
     * @throws IOException if the view or the configuration cannot be read
     */
    @Override
    public void start(Stage stage) throws IOException {
        try {
            int pageSize = readPageSize();

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/views/users-view.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 620);
            UserController controller = loader.getController();
            createServices(controller, pageSize);

            stage.setTitle("ToyNetwork");
            stage.setScene(scene);
            stage.show();
        } catch (RepositoryException | ValidationException | IllegalArgumentException e) {
            MessageAlert.showError(stage, e.getMessage());
        }
    }

    /**
     * Creates the services with repositories built by the factory and gives them to the controller.
     *
     * @param controller the main window controller
     * @param pageSize   number of rows per page
     */
    private void createServices(UserController controller, int pageSize) {
        Validator<User> atSignAtEnd = user -> {
            if (user.getEmail().endsWith("@")) {
                throw new ValidationException("Adresa de email se termina cu @! Introdu o adresa valida!");
            }
        };
        Validator<User> specialCharacters = user -> {
            String username = user.getUsername();
            if (username.contains("*") || username.contains("&") || username.contains("#")) {
                throw new ValidationException("Username nu poate contine caractere speciale!");
            }
        };
        Validator<User> userValidator = new UserValidator().andThen(atSignAtEnd).andThen(specialCharacters);

        RepositoryFactory factory = new RepositoryFactory();
        RepoInterface<Integer, User> userRepo = factory.createUserRepository(userValidator);
        RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo =
                factory.createFriendshipRepository(new FriendshipValidator());

        CererePrietenieRepository requestRepo = factory.createFriendRequestRepository();

        FriendshipService friendshipService = new FriendshipService(friendshipRepo, userRepo);
        controller.setServices(
                new UserService(userRepo, friendshipRepo),
                friendshipService,
                new CererePrietenieService(requestRepo, friendshipService, userRepo),
                pageSize);
        controller.setRaportService(new RaportService(userRepo, friendshipRepo, requestRepo));
    }

    /**
     * Reads the page size from config.properties.
     *
     * @return the configured page size, or 5 if it is missing
     * @throws IOException if the configuration cannot be read
     */
    private int readPageSize() throws IOException {
        Properties properties = new Properties();
        try (InputStream in = StartApplication.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new RepositoryException("config.properties nu e pe classpath");
            }
            properties.load(in);
        }
        return Integer.parseInt(properties.getProperty("page.size", "5").trim());
    }
}
