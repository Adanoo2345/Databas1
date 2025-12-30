package se.kth.adanoo.databas1.view;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import se.kth.adanoo.databas1.controller.HelloController;

import java.net.URL;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        // Debug (så du ser att rätt klass körs)
        System.out.println("Running: " + getClass().getName());

        // Testa flera paths (utan att du flyttar FXML)
        URL fxml = findFxml();
        if (fxml == null) {
            throw new IllegalStateException(
                    "Kunde inte hitta hello-view.fxml i classpath.\n" +
                            "Testade:\n" +
                            " - se.kth.adanoo.databas1/hello-view.fxml\n" +
                            " - se/kth/adanoo/databas1/hello-view.fxml\n" +
                            "Tips: kör Maven 'process-resources' eller 'package' och testa igen."
            );
        }

        System.out.println("FXML found at: " + fxml);

        FXMLLoader loader = new FXMLLoader(fxml);
        Scene scene = new Scene(loader.load(), 700, 500);

        HelloController controller = loader.getController();
        stage.setOnCloseRequest(e -> controller.shutdown());

        stage.setTitle("DataBas1");
        stage.setScene(scene);
        stage.show();
    }

    private URL findFxml() {
        // 1) Din nuvarande "punkt-mapp" i resources:
        URL u1 = ClassLoader.getSystemResource("se.kth.adanoo.databas1/hello-view.fxml");
        if (u1 != null) return u1;

        // 2) Om den i output faktiskt blir "riktig" mappstruktur:
        URL u2 = ClassLoader.getSystemResource("se/kth/adanoo/databas1/hello-view.fxml");
        if (u2 != null) return u2;

        // 3) Fallback via class getResource (ibland behövs)
        URL u3 = HelloApplication.class.getResource("/se.kth.adanoo.databas1/hello-view.fxml");
        if (u3 != null) return u3;

        URL u4 = HelloApplication.class.getResource("/se/kth/adanoo/databas1/hello-view.fxml");
        return u4;
    }

    public static void main(String[] args) {
        launch();
    }
}
