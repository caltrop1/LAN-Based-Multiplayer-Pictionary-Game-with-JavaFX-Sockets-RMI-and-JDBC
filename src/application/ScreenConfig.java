package application;

import java.awt.Dimension;
import java.awt.Toolkit;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class ScreenConfig {
    private static final Dimension SCREEN_SIZE = Toolkit.getDefaultToolkit().getScreenSize();

    public static final double SCREEN_WIDTH = SCREEN_SIZE.getWidth();
    public static final double SCREEN_HEIGHT = SCREEN_SIZE.getHeight();

    private static final double WINDOW_WIDTH = Math.max(960, SCREEN_WIDTH * 0.92);
    private static final double WINDOW_HEIGHT = Math.max(640, SCREEN_HEIGHT * 0.88);

    private ScreenConfig() {
    }

    public static Scene createScene(Parent root) {
        return new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
    }

    public static void configureStage(Stage stage) {
        stage.setMinWidth(Math.min(960, SCREEN_WIDTH));
        stage.setMinHeight(Math.min(640, SCREEN_HEIGHT));
        stage.setWidth(Math.min(WINDOW_WIDTH, SCREEN_WIDTH));
        stage.setHeight(Math.min(WINDOW_HEIGHT, SCREEN_HEIGHT));
        stage.setResizable(true);
        stage.centerOnScreen();
    }

    public static void setScene(Stage stage, Parent root) {
        stage.setScene(createScene(root));
        configureStage(stage);
    }
}
