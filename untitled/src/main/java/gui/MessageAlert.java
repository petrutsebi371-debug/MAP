package gui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Utility class for displaying informational, error, and confirmation dialog alerts in JavaFX.
 */
public final class MessageAlert {

    private MessageAlert() {
    }

    /**
     * Displays a modal alert dialog with the specified type, header, and message content.
     *
     * @param owner  the parent {@link Stage} (may be {@code null})
     * @param type   the {@link Alert.AlertType}
     * @param header the header text displayed in the dialog
     * @param text   the body message displayed in the dialog
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert message = new Alert(type);
        message.setHeaderText(header);
        message.setContentText(text);
        if (owner != null) {
            message.initOwner(owner);
        }
        message.showAndWait();
    }

    /**
     * Displays a modal error alert dialog with the specified error description.
     *
     * @param owner the parent {@link Stage} (may be {@code null})
     * @param text  the error message to display
     */
    public static void showErrorMessage(Stage owner, String text) {
        Alert message = new Alert(Alert.AlertType.ERROR);
        message.setTitle("Eroare");
        message.setHeaderText("Operatiunea a esuat");
        message.setContentText(text);
        if (owner != null) {
            message.initOwner(owner);
        }
        message.showAndWait();
    }

    /**
     * Displays a modal confirmation dialog and returns whether the user clicked OK.
     *
     * @param owner  the parent {@link Stage} (may be {@code null})
     * @param header the confirmation prompt header
     * @param text   the confirmation details
     * @return {@code true} if the user confirmed with OK, {@code false} otherwise
     */
    public static boolean showConfirmation(Stage owner, String header, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmare");
        alert.setHeaderText(header);
        alert.setContentText(text);
        if (owner != null) {
            alert.initOwner(owner);
        }
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }
}