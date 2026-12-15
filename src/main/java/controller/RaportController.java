package controller;

import Domain.User;
import Domain.rapoarte.IstoricItem;
import Domain.rapoarte.LunaStat;
import Domain.rapoarte.StatusStat;
import Domain.rapoarte.Sugestie;
import Domain.rapoarte.UserStat;
import Service.RaportService;
import VE.RepositoryException;
import VE.ValidationException;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Controller of the reports window: one tab for every report (R1-R4) of the current user.
 * The reports are computed only when the user presses "Genereaza".
 */
public class RaportController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    /** Month label on the bar chart, e.g. "Mar 2025". */
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private RaportService raportService;
    private User currentUser;
    private Stage stage;

    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private TableView<IstoricItem> istoricTable;
    @FXML private TableColumn<IstoricItem, String> istoricDateColumn;
    @FXML private TableColumn<IstoricItem, String> istoricTipColumn;
    @FXML private TableColumn<IstoricItem, String> istoricUserColumn;
    @FXML private TableColumn<IstoricItem, String> istoricStatusColumn;

    @FXML private Spinner<Integer> topSpinner;
    @FXML private TableView<UserStat> topTable;
    @FXML private TableColumn<UserStat, String> topUsernameColumn;
    @FXML private TableColumn<UserStat, String> topNameColumn;
    @FXML private TableColumn<UserStat, String> topCountColumn;

    @FXML private Spinner<Integer> sugestiiSpinner;
    @FXML private TableView<Sugestie> sugestiiTable;
    @FXML private TableColumn<Sugestie, String> sugestieUsernameColumn;
    @FXML private TableColumn<Sugestie, String> sugestieNameColumn;
    @FXML private TableColumn<Sugestie, String> sugestieCountColumn;

    @FXML private PieChart statusChart;
    @FXML private BarChart<String, Number> luniChart;

    /**
     * Configures the columns and the spinners. Called by FXMLLoader.
     */
    @FXML
    private void initialize() {
        fromPicker.setValue(LocalDate.now().minusMonths(1));
        toPicker.setValue(LocalDate.now());

        istoricDateColumn.setCellValueFactory(c -> text(c.getValue().data().format(DATE_FORMAT)));
        istoricTipColumn.setCellValueFactory(c -> text(c.getValue().tip()));
        istoricUserColumn.setCellValueFactory(c -> text(username(c.getValue().cuCine())));
        istoricStatusColumn.setCellValueFactory(c ->
                text(c.getValue().status() == null ? "-" : c.getValue().status().name()));

        topSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 10));
        topUsernameColumn.setCellValueFactory(c -> text(username(c.getValue().user())));
        topNameColumn.setCellValueFactory(c -> text(fullName(c.getValue().user())));
        topCountColumn.setCellValueFactory(c -> text(String.valueOf(c.getValue().nrPrieteni())));

        sugestiiSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 10));
        sugestieUsernameColumn.setCellValueFactory(c -> text(username(c.getValue().user())));
        sugestieNameColumn.setCellValueFactory(c -> text(fullName(c.getValue().user())));
        sugestieCountColumn.setCellValueFactory(c -> text(String.valueOf(c.getValue().prieteniComuni())));
    }

    /**
     * Gives the controller its service and the user the reports are about.
     *
     * @param raportService the report service
     * @param currentUser   the user selected in the main window
     * @param stage         the reports window
     */
    public void setService(RaportService raportService, User currentUser, Stage stage) {
        this.raportService = raportService;
        this.currentUser = currentUser;
        this.stage = stage;
    }

    /**
     * R1: shows the history of the current user for the chosen period.
     */
    @FXML
    private void onIstoric() {
        try {
            List<IstoricItem> istoric = raportService.istoric(currentUser.getId(),
                    fromPicker.getValue(), toPicker.getValue());
            istoricTable.setItems(FXCollections.observableArrayList(istoric));
            if (istoric.isEmpty())
                MessageAlert.showInfo(stage, "Nu exista activitate in perioada aleasa.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(stage, e.getMessage());
        }
    }

    /**
     * R2: shows the top N users by number of friends.
     */
    @FXML
    private void onTop() {
        try {
            List<UserStat> top = raportService.topUtilizatori(topSpinner.getValue());
            topTable.setItems(FXCollections.observableArrayList(top));
            if (top.isEmpty())
                MessageAlert.showInfo(stage, "Nu exista prietenii in retea.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(stage, e.getMessage());
        }
    }

    /**
     * R3: shows the friend suggestions for the current user.
     */
    @FXML
    private void onSugestii() {
        try {
            List<Sugestie> sugestii = raportService.sugestii(currentUser.getId(), sugestiiSpinner.getValue());
            sugestiiTable.setItems(FXCollections.observableArrayList(sugestii));
            if (sugestii.isEmpty())
                MessageAlert.showInfo(stage, currentUser.getUsername() + " nu are sugestii de prietenie.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(stage, e.getMessage());
        }
    }

    /**
     * R4: shows the requests per status (pie chart) and the new friendships per month (bar chart).
     */
    @FXML
    private void onStatistici() {
        try {
            List<StatusStat> statusuri = raportService.cereriPeStatus(currentUser.getId());
            List<LunaStat> luni = raportService.prieteniiPeLuni(currentUser.getId());

            statusChart.setData(FXCollections.observableArrayList(statusuri.stream()
                    .filter(s -> s.nr() > 0)
                    .map(s -> new PieChart.Data(s.status().name() + " (" + s.nr() + ")", s.nr()))
                    .toList()));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().setAll(luni.stream()
                    .map(l -> new XYChart.Data<String, Number>(l.luna().format(MONTH_FORMAT), l.nr()))
                    .toList());
            luniChart.getData().setAll(List.of(series));

            if (statusChart.getData().isEmpty() && luni.isEmpty())
                MessageAlert.showInfo(stage, currentUser.getUsername() + " nu are cereri si nici prietenii.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showError(stage, e.getMessage());
        }
    }

    private static ReadOnlyStringWrapper text(String value) {
        return new ReadOnlyStringWrapper(value);
    }

    private static String username(User user) {
        return user == null ? "(sters)" : user.getUsername();
    }

    private static String fullName(User user) {
        return user == null ? "" : user.getFirst_name() + " " + user.getLast_name();
    }
}
