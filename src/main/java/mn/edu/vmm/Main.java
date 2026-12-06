package mn.edu.vmm;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;

import mn.edu.vmm.ui.DashboardView;
import mn.edu.vmm.ui.MainController;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        DashboardView dashboardView =
                new DashboardView();

        new MainController(dashboardView);

        // Жижиг дэлгэц дээр бүх хэсэг scroll-оор харагдана
        ScrollPane root = new ScrollPane(dashboardView);
        root.setFitToWidth(true);
        root.setFitToHeight(true);

        Scene scene = new Scene(
                root,
                1280,
                820
        );

        stage.setTitle("Virtual Memory Manager");

        stage.setMinWidth(1000);
        stage.setMinHeight(650);

        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
