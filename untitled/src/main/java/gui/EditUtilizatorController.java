package gui;

import domain.Utilizator;
import domain.validators.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.ServiceException;
import service.UtilizatorService;

/**
 * Controller for the modal window used to add a new {@link Utilizator} or edit an existing one.
 */
public class EditUtilizatorController {
    @FXML
    private Label labelTitle;

    @FXML
    private TextField textFieldFirstName;

    @FXML
    private TextField textFieldLastName;

    private UtilizatorService userService;
    private Stage dialogStage;
    private Utilizator user;

    /**
     * Injects the user service, dialog stage, and target user into the controller.
     *
     * @param userService the service managing user persistence
     * @param dialogStage the modal stage hosting this view
     * @param user        the user being edited, or {@code null} when creating a new user
     */
    public void setService(UtilizatorService userService, Stage dialogStage, Utilizator user) {
        this.userService = userService;
        this.dialogStage = dialogStage;
        this.user = user;

        if (user != null) {
            labelTitle.setText("Modifica Utilizator (ID: " + user.getId() + ")");
            textFieldFirstName.setText(user.getFirstName());
            textFieldLastName.setText(user.getLastName());
        } else {
            labelTitle.setText("Adauga Utilizator Nou");
            textFieldFirstName.clear();
            textFieldLastName.clear();
        }
    }

    /**
     * Saves the new or updated user and closes the dialog on success.
     */
    @FXML
    public void handleSave() {
        String firstName = textFieldFirstName.getText();
        String lastName = textFieldLastName.getText();

        try {
            if (user == null) {
                userService.addUser(firstName, lastName);
                MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                        "Salvare reusita", "Utilizatorul a fost adaugat cu succes!");
            } else {
                userService.updateUser(user.getId(), firstName, lastName);
                MessageAlert.showMessage(dialogStage, Alert.AlertType.INFORMATION,
                        "Actualizare reusita", "Utilizatorul a fost modificat cu succes!");
            }
            dialogStage.close();
        } catch (ValidationException | RepositoryException | IllegalArgumentException | ServiceException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Closes the dialog without saving changes.
     */
    @FXML
    public void handleCancel() {
        dialogStage.close();
    }
}