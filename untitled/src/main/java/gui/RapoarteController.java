package gui;

import domain.IstoricItem;
import domain.LunaStat;
import domain.StatisticiRaport;
import domain.StatusStat;
import domain.SugestiePrietenie;
import domain.UserStat;
import domain.Utilizator;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.RaportService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the on-demand reports window covering activity history, top users,
 * friend suggestions, and network-wide statistics.
 */
public class RapoarteController {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label labelUserCurent;

    // R1 - Istoric pe perioada
    @FXML
    private DatePicker datePickerFrom;
    @FXML
    private DatePicker datePickerTo;
    @FXML
    private TableView<IstoricItem> tableIstoric;
    @FXML
    private TableColumn<IstoricItem, String> colIstoricData;
    @FXML
    private TableColumn<IstoricItem, String> colIstoricTip;
    @FXML
    private TableColumn<IstoricItem, String> colIstoricPartener;
    @FXML
    private TableColumn<IstoricItem, String> colIstoricStatus;

    // R2 - Top N utilizatori
    @FXML
    private Spinner<Integer> spinnerTopN;
    @FXML
    private TableView<UserStat> tableTopN;
    @FXML
    private TableColumn<UserStat, Integer> colTopLoc;
    @FXML
    private TableColumn<UserStat, String> colTopNume;
    @FXML
    private TableColumn<UserStat, Long> colTopPrieteni;

    // R3 - Sugestii de prietenie
    @FXML
    private TableView<SugestiePrietenie> tableSugestii;
    @FXML
    private TableColumn<SugestiePrietenie, String> colSugestieNume;
    @FXML
    private TableColumn<SugestiePrietenie, Long> colSugestieComuni;

    // R4 - Statistici
    @FXML
    private PieChart pieChartCereri;
    @FXML
    private BarChart<String, Number> barChartPrietenii;

    private final ObservableList<IstoricItem> istoricModel = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topNModel = FXCollections.observableArrayList();
    private final ObservableList<SugestiePrietenie> sugestiiModel = FXCollections.observableArrayList();

    private RaportService raportService;
    private Utilizator currentUser;

    /**
     * Initializes table columns, models, and default spinner bounds.
     */
    @FXML
    public void initialize() {
        colIstoricData.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().date().format(DATE_FORMATTER)));
        colIstoricTip.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().tip()));
        colIstoricPartener.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().partener()));
        colIstoricStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().status()));
        tableIstoric.setItems(istoricModel);

        spinnerTopN.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
        colTopLoc.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(tableTopN.getItems().indexOf(cell.getValue()) + 1));
        colTopNume.setCellValueFactory(cell -> {
            Utilizator u = cell.getValue().user();
            return new SimpleStringProperty(u.getFirstName() + " " + u.getLastName() + " (ID: " + u.getId() + ")");
        });
        colTopPrieteni.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().nrPrieteni()));
        tableTopN.setItems(topNModel);

        colSugestieNume.setCellValueFactory(cell -> {
            Utilizator u = cell.getValue().user();
            return new SimpleStringProperty(u.getFirstName() + " " + u.getLastName() + " (ID: " + u.getId() + ")");
        });
        colSugestieComuni.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().prieteniComuni()));
        tableSugestii.setItems(sugestiiModel);

        datePickerFrom.setValue(LocalDate.now().minusMonths(1));
        datePickerTo.setValue(LocalDate.now());
    }

    /**
     * Injects the {@link RaportService} and the currently selected user from the main window.
     *
     * @param raportService the report service
     * @param currentUser   the active user (may be {@code null} if none was selected)
     */
    public void setService(RaportService raportService, Utilizator currentUser) {
        this.raportService = raportService;
        this.currentUser = currentUser;

        if (currentUser != null) {
            labelUserCurent.setText("Utilizator curent: " + currentUser.getFirstName() + " " + currentUser.getLastName()
                    + " (ID: " + currentUser.getId() + ")");
        } else {
            labelUserCurent.setText("Utilizator curent: niciunul selectat (selecteaza un utilizator in fereastra principala pentru R1/R3)");
        }
    }

    private Stage getStage() {
        return (Stage) labelUserCurent.getScene().getWindow();
    }

    /**
     * Generates report R1 (chronological activity within the selected date range).
     */
    @FXML
    public void handleGenereazaIstoric() {
        try {
            if (currentUser == null) {
                MessageAlert.showErrorMessage(getStage(), "Selecteaza mai intai un utilizator in fereastra principala!");
                return;
            }
            List<IstoricItem> rezultat = raportService.getIstoricPerioada(
                    currentUser.getId(),
                    datePickerFrom.getValue(),
                    datePickerTo.getValue()
            );
            istoricModel.setAll(rezultat);

            if (rezultat.isEmpty()) {
                MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                        "Raport gol", "Nu exista prietenii sau cereri in perioada selectata.");
            }
        } catch (IllegalArgumentException | RepositoryException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Generates report R2 (top N users ranked by friend count).
     */
    @FXML
    public void handleGenereazaTopN() {
        try {
            Integer n = spinnerTopN.getValue();
            if (n == null) {
                MessageAlert.showErrorMessage(getStage(), "Introdu o valoare valida pentru N!");
                return;
            }
            List<UserStat> rezultat = raportService.getTopNUtilizatori(n);
            topNModel.setAll(rezultat);

            if (rezultat.isEmpty()) {
                MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                        "Raport gol", "Nu exista utilizatori in baza de date.");
            }
        } catch (IllegalArgumentException | RepositoryException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Generates report R3 (friend-of-a-friend suggestions ordered by mutual friend count).
     */
    @FXML
    public void handleGenereazaSugestii() {
        try {
            if (currentUser == null) {
                MessageAlert.showErrorMessage(getStage(), "Selecteaza mai intai un utilizator in fereastra principala!");
                return;
            }
            List<SugestiePrietenie> rezultat = raportService.getSugestiiPrietenie(currentUser.getId());
            sugestiiModel.setAll(rezultat);

            if (rezultat.isEmpty()) {
                MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                        "Raport gol", "Nu exista sugestii de prietenie pentru utilizatorul curent.");
            }
        } catch (IllegalArgumentException | RepositoryException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Generates report R4 (request status pie chart and monthly friendships bar chart).
     */
    @FXML
    public void handleGenereazaStatistici() {
        try {
            StatisticiRaport stats = raportService.getStatistici();

            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
            long totalCereri = 0;
            for (StatusStat stat : stats.cereriPeStatus()) {
                totalCereri += stat.numar();
                pieData.add(new PieChart.Data(stat.status().name() + " (" + stat.numar() + ")", stat.numar()));
            }
            pieChartCereri.setData(pieData);

            barChartPrietenii.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Prietenii noi");
            for (LunaStat lunaStat : stats.prieteniiPeLuni()) {
                series.getData().add(new XYChart.Data<>(lunaStat.luna(), lunaStat.numar()));
            }
            barChartPrietenii.getData().add(series);

            if (totalCereri == 0 && stats.prieteniiPeLuni().isEmpty()) {
                MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                        "Raport gol", "Nu exista cereri sau prietenii inregistrate pentru statistici.");
            }
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }
}