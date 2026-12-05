package gui;

import domain.CererePrietenie;
import domain.Prietenie;
import domain.Utilizator;
import domain.validators.CererePrietenieValidator;
import domain.validators.PrietenieValidator;
import domain.validators.UtilizatorValidator;
import domain.validators.ValidationException;
import domain.validators.Validator;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryException;
import repository.RepositoryFactory;
import service.CererePrietenieService;
import service.PrietenieService;
import service.RaportService;
import service.UtilizatorService;

import java.io.IOException;

/**
 * JavaFX application entry point wiring validators, repositories, services, and the primary stage.
 */
public class StartApplication extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            Validator<Utilizator> userValidator = new UtilizatorValidator()
                    .andThen(user -> {
                        if (user.getFirstName().trim().length() < 2 || user.getLastName().trim().length() < 2) {
                            throw new ValidationException("Numele si prenumele trebuie sa contina cel putin 2 caractere!");
                        }
                    });
            Validator<Prietenie> friendshipValidator = new PrietenieValidator();
            Validator<CererePrietenie> requestValidator = new CererePrietenieValidator();

            RepositoryFactory factory = new RepositoryFactory();
            Repository<Long, Utilizator> userRepo = factory.createUtilizatorRepository(userValidator);
            Repository<Long, Prietenie> friendshipRepo = factory.createPrietenieRepository(friendshipValidator);
            Repository<Long, CererePrietenie> requestRepo = factory.createCererePrietenieRepository(requestValidator);
            int pageSize = factory.getPageSize();

            UtilizatorService userService = new UtilizatorService(userRepo);
            PrietenieService friendshipService = new PrietenieService(userRepo, friendshipRepo);
            CererePrietenieService requestService = new CererePrietenieService(userRepo, requestRepo, friendshipService);
            RaportService raportService = new RaportService(userRepo, friendshipRepo, requestRepo);

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/gui/main-view.fxml"));
            Scene scene = new Scene(loader.load());

            MainController controller = loader.getController();
            controller.setServices(userService, friendshipService, requestService, raportService, pageSize);

            primaryStage.setTitle("Retea de Socializare - JavaFX");
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (RepositoryException | IOException e) {
            MessageAlert.showMessage(null, Alert.AlertType.ERROR,
                    "Eroare la pornirea aplicatiei", e.getMessage());
        }
    }

    /**
     * Launches the JavaFX runtime.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}