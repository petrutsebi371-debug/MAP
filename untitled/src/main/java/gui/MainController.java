package gui;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.Utilizator;
import domain.validators.ValidationException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.CererePrietenieService;
import service.PrietenieService;
import service.RaportService;
import service.ServiceException;
import service.UtilizatorService;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.EntityChangeEvent;
import utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Primary JavaFX controller managing paginated users, paginated friendships,
 * friend requests, and navigation to the reports view.
 */
public class MainController implements Observer<EntityChangeEvent<Utilizator>> {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label labelSelectedUser;

    @FXML
    private TableView<Utilizator> tableViewUsers;
    @FXML
    private TableColumn<Utilizator, Long> colUserId;
    @FXML
    private TableColumn<Utilizator, String> colUserFirstName;
    @FXML
    private TableColumn<Utilizator, String> colUserLastName;
    @FXML
    private Button btnPrevUsers;
    @FXML
    private Button btnNextUsers;
    @FXML
    private Label labelUsersPage;

    @FXML
    private TableView<Utilizator> tableViewFriends;
    @FXML
    private TableColumn<Utilizator, Long> colFriendId;
    @FXML
    private TableColumn<Utilizator, String> colFriendFirstName;
    @FXML
    private TableColumn<Utilizator, String> colFriendLastName;
    @FXML
    private Button btnPrevFriends;
    @FXML
    private Button btnNextFriends;
    @FXML
    private Label labelFriendsPage;

    @FXML
    private ComboBox<Utilizator> comboBoxTargetUser;

    @FXML
    private TableView<CererePrietenie> tableViewRequests;
    @FXML
    private TableColumn<CererePrietenie, String> colReqFrom;
    @FXML
    private TableColumn<CererePrietenie, StatusCerere> colReqStatus;
    @FXML
    private TableColumn<CererePrietenie, String> colReqDate;

    private final ObservableList<Utilizator> usersModel = FXCollections.observableArrayList();
    private final ObservableList<Utilizator> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();

    private UtilizatorService userService;
    private PrietenieService friendshipService;
    private CererePrietenieService requestService;
    private RaportService raportService;
    private int pageSize = 5;

    private int currentUserPage = 0;
    private int totalUserPages = 0;
    private int currentFriendPage = 0;
    private int totalFriendPages = 0;
    private Utilizator currentUser;

    /**
     * Initializes table columns, observable lists, combo box rendering, and selection listeners.
     */
    @FXML
    public void initialize() {
        colUserId.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getId()));
        colUserFirstName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFirstName()));
        colUserLastName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLastName()));
        tableViewUsers.setItems(usersModel);

        colFriendId.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getId()));
        colFriendFirstName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFirstName()));
        colFriendLastName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLastName()));
        tableViewFriends.setItems(friendsModel);

        colReqFrom.setCellValueFactory(cell -> {
            Utilizator from = cell.getValue().getFrom();
            return new SimpleStringProperty(from.getFirstName() + " " + from.getLastName() + " (ID: " + from.getId() + ")");
        });
        colReqStatus.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getStatus()));
        colReqDate.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate().format(DATE_FORMATTER)));
        tableViewRequests.setItems(requestsModel);

        comboBoxTargetUser.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Utilizator item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getFirstName() + " " + item.getLastName() + " (ID: " + item.getId() + ")");
            }
        });
        comboBoxTargetUser.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Utilizator item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getFirstName() + " " + item.getLastName() + " (ID: " + item.getId() + ")");
            }
        });

        tableViewUsers.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                setCurrentUser(newSelection);
            }
        });
    }

    /**
     * Injects the application services and page size, registers observers, and loads initial data.
     *
     * @param userService       the user service
     * @param friendshipService the friendship service
     * @param requestService    the friend request service
     * @param raportService     the report service
     * @param pageSize          the configured number of items per page
     */
    public void setServices(UtilizatorService userService,
                            PrietenieService friendshipService,
                            CererePrietenieService requestService,
                            RaportService raportService,
                            int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.requestService = requestService;
        this.raportService = raportService;
        this.pageSize = pageSize;

        this.userService.addObserver(this);
        this.friendshipService.addObserver(event -> refreshCurrentUserPanels());
        this.requestService.addObserver(event -> refreshCurrentUserPanels());

        loadUsersPage();
    }

    @Override
    public void update(EntityChangeEvent<Utilizator> event) {
        loadUsersPage();
        if (currentUser != null) {
            userService.findOne(currentUser.getId()).ifPresentOrElse(
                    this::setCurrentUser,
                    this::clearCurrentUser
            );
        }
    }

    private Stage getStage() {
        return (Stage) tableViewUsers.getScene().getWindow();
    }

    private void setCurrentUser(Utilizator user) {
        boolean userChanged = currentUser == null || !Objects.equals(currentUser.getId(), user.getId());
        this.currentUser = user;
        labelSelectedUser.setText("Utilizator curent: " + user.getFirstName() + " " + user.getLastName()
                + " (ID: " + user.getId() + ")");
        if (userChanged) {
            currentFriendPage = 0;
        }
        refreshCurrentUserPanels();
    }

    private void clearCurrentUser() {
        this.currentUser = null;
        labelSelectedUser.setText("Utilizator curent: niciunul selectat (selecteaza un rand din tabelul din stanga)");
        friendsModel.clear();
        requestsModel.clear();
        labelFriendsPage.setText("Pagina 0 din 0");
        btnPrevFriends.setDisable(true);
        btnNextFriends.setDisable(true);
    }

    private void refreshCurrentUserPanels() {
        if (currentUser != null) {
            loadFriendsPage(currentUser.getId());
            loadReceivedRequests(currentUser.getId());
        }
    }

    private void loadUsersPage() {
        try {
            Page<Utilizator> page = userService.findAllOnPage(new Pageable(currentUserPage, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            totalUserPages = (int) Math.ceil((double) totalElements / pageSize);

            if (currentUserPage > 0 && currentUserPage >= totalUserPages) {
                currentUserPage = Math.max(0, totalUserPages - 1);
                page = userService.findAllOnPage(new Pageable(currentUserPage, pageSize));
                totalElements = page.getTotalNumberOfElements();
                totalUserPages = (int) Math.ceil((double) totalElements / pageSize);
            }

            List<Utilizator> items = new ArrayList<>();
            page.getElementsOnPage().forEach(items::add);
            usersModel.setAll(items);

            int displayedPage = totalUserPages == 0 ? 0 : currentUserPage + 1;
            labelUsersPage.setText("Pagina " + displayedPage + " din " + totalUserPages + " (Total: " + totalElements + ")");
            btnPrevUsers.setDisable(currentUserPage == 0);
            btnNextUsers.setDisable(currentUserPage + 1 >= totalUserPages);

            comboBoxTargetUser.setItems(FXCollections.observableArrayList(userService.getAllUsers()));
        } catch (RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void loadFriendsPage(Long userId) {
        try {
            Page<Utilizator> page = friendshipService.findFriendsOnPage(userId, new Pageable(currentFriendPage, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            totalFriendPages = (int) Math.ceil((double) totalElements / pageSize);

            if (currentFriendPage > 0 && currentFriendPage >= totalFriendPages) {
                currentFriendPage = Math.max(0, totalFriendPages - 1);
                page = friendshipService.findFriendsOnPage(userId, new Pageable(currentFriendPage, pageSize));
                totalElements = page.getTotalNumberOfElements();
                totalFriendPages = (int) Math.ceil((double) totalElements / pageSize);
            }

            List<Utilizator> items = new ArrayList<>();
            page.getElementsOnPage().forEach(items::add);
            friendsModel.setAll(items);

            int displayedPage = totalFriendPages == 0 ? 0 : currentFriendPage + 1;
            labelFriendsPage.setText("Pagina " + displayedPage + " din " + totalFriendPages + " (Total: " + totalElements + ")");
            btnPrevFriends.setDisable(currentFriendPage == 0);
            btnNextFriends.setDisable(currentFriendPage + 1 >= totalFriendPages);
        } catch (RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void loadReceivedRequests(Long userId) {
        try {
            requestsModel.setAll(requestService.getReceivedRequests(userId));
        } catch (RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Opens the on-demand reports window for the currently selected user.
     */
    @FXML
    public void handleOpenRapoarte() {
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/gui/rapoarte-view.fxml"));
            Scene scene = new Scene(loader.load());

            Stage reportStage = new Stage();
            reportStage.setTitle("Rapoarte Retea de Socializare");
            reportStage.initModality(Modality.WINDOW_MODAL);
            reportStage.initOwner(getStage());
            reportStage.setScene(scene);

            RapoarteController controller = loader.getController();
            controller.setService(raportService, currentUser);

            reportStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Nu s-a putut deschide fereastra de rapoarte: " + e.getMessage());
        }
    }

    /**
     * Navigates to the previous page of users.
     */
    @FXML
    public void handlePrevUsers() {
        if (currentUserPage > 0) {
            currentUserPage--;
            loadUsersPage();
        }
    }

    /**
     * Navigates to the next page of users.
     */
    @FXML
    public void handleNextUsers() {
        if (currentUserPage + 1 < totalUserPages) {
            currentUserPage++;
            loadUsersPage();
        }
    }

    /**
     * Navigates to the previous page of friends for the active user.
     */
    @FXML
    public void handlePrevFriends() {
        if (currentUser != null && currentFriendPage > 0) {
            currentFriendPage--;
            loadFriendsPage(currentUser.getId());
        }
    }

    /**
     * Navigates to the next page of friends for the active user.
     */
    @FXML
    public void handleNextFriends() {
        if (currentUser != null && currentFriendPage + 1 < totalFriendPages) {
            currentFriendPage++;
            loadFriendsPage(currentUser.getId());
        }
    }

    /**
     * Opens the modal user dialog in creation mode ({@code null} user).
     */
    @FXML
    public void handleAddUser() {
        showUserEditDialog(null);
    }

    /**
     * Opens the modal user dialog in edit mode for the currently selected user.
     */
    @FXML
    public void handleEditUser() {
        Utilizator selected = tableViewUsers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(getStage(), "Selecteaza un utilizator din tabel pentru modificare!");
            return;
        }
        showUserEditDialog(selected);
    }

    /**
     * Deletes the selected user and their friendships after user confirmation.
     */
    @FXML
    public void handleDeleteUser() {
        Utilizator selected = tableViewUsers.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(getStage(), "Selecteaza un utilizator din tabel pentru stergere!");
            return;
        }

        boolean confirmed = MessageAlert.showConfirmation(
                getStage(),
                "Stergere utilizator",
                "Esti sigur ca vrei sa stergi utilizatorul " + selected.getFirstName() + " " + selected.getLastName() + "?"
        );
        if (!confirmed) {
            return;
        }

        try {
            friendshipService.removeAllFriendshipsOfUser(selected.getId());
            userService.removeUser(selected.getId());
            MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                    "Stergere reusita", "Utilizatorul a fost sters!");
        } catch (ValidationException | RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void showUserEditDialog(Utilizator user) {
        try {
            FXMLLoader loader = new FXMLLoader(MainController.class.getResource("/gui/edit-utilizator-view.fxml"));
            Scene scene = new Scene(loader.load());

            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Adauga Utilizator" : "Modifica Utilizator");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(getStage());
            dialogStage.setScene(scene);

            EditUtilizatorController controller = loader.getController();
            controller.setService(userService, dialogStage, user);

            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Nu s-a putut deschide fereastra de editare: " + e.getMessage());
        }
    }

    /**
     * Sends a friend request from the active user to the target user selected in the combo box.
     */
    @FXML
    public void handleSendRequest() {
        try {
            if (currentUser == null) {
                throw new IllegalArgumentException("Selecteaza mai intai utilizatorul curent din tabel!");
            }
            Utilizator target = comboBoxTargetUser.getValue();
            if (target == null) {
                throw new IllegalArgumentException("Alege destinatarul din lista derulanta!");
            }

            requestService.sendRequest(currentUser.getId(), target.getId());
            MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                    "Invitatie trimisa",
                    "Cererea de prietenie catre " + target.getFirstName() + " " + target.getLastName() + " a fost trimisa!");
        } catch (ValidationException | RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Approves the selected incoming friend request for the active user.
     */
    @FXML
    public void handleApproveRequest() {
        respondToSelectedRequest(true);
    }

    /**
     * Rejects the selected incoming friend request for the active user.
     */
    @FXML
    public void handleRejectRequest() {
        respondToSelectedRequest(false);
    }

    private void respondToSelectedRequest(boolean approve) {
        try {
            if (currentUser == null) {
                throw new IllegalArgumentException("Selecteaza mai intai utilizatorul curent din tabel!");
            }
            CererePrietenie selectedRequest = tableViewRequests.getSelectionModel().getSelectedItem();
            if (selectedRequest == null) {
                throw new IllegalArgumentException("Selecteaza o cerere de prietenie din tabel!");
            }

            requestService.respondToRequest(selectedRequest.getId(), currentUser.getId(), approve);
            String msg = approve
                    ? "Cererea a fost aprobata si prietenia a fost adaugata!"
                    : "Cererea de prietenie a fost respinsa!";
            MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION, "Raspuns inregistrat", msg);
        } catch (ValidationException | RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }
}