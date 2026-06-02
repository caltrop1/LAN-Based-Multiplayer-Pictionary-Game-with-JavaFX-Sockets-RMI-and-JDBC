package application;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));

        Parent root = loader.load();

        stage.setTitle("Pictomania");
        stage.getIcons().add(new Image(getClass().getResourceAsStream("/favicon.png")));
        stage.setScene(ScreenConfig.createScene(root));
        ScreenConfig.configureStage(stage);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
