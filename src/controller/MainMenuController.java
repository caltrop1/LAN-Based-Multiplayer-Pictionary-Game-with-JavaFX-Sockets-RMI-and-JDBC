package controller;

import java.io.IOException;
import application.AudioManager;
import application.ScreenConfig;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import network.NetworkSession;

public class MainMenuController {

    @FXML
    private Button createRoomBtn;
    @FXML
    private Button joinRoomBtn;
    @FXML
    private Button statisticsBtn;
    @FXML
    private Button exitBtn;

    @FXML
    public void initialize() {
        System.out.println("MainMenuController initialized");
        AudioManager.playMenuMusic();
        setupButtonHoverEvents();
        setupButtonClickEvents();
    }

    private void setupButtonHoverEvents() {
        Button[] buttons = { createRoomBtn, joinRoomBtn, statisticsBtn, exitBtn };
        for (Button btn : buttons) {
            btn.setOnMouseEntered(this::playHoverSound);
        }
    }

    private void setupButtonClickEvents() {
        // Retained only for hover/click audio setup if needed
    }

    @FXML
    private void handleCreateRoom(ActionEvent event) {
        System.out.println("handleCreateRoom called");
        playClickSound();
        openScene(event, "/fxml/CreateRoom.fxml");
    }

    @FXML
    private void handleJoinRoom(ActionEvent event) {
        System.out.println("handleJoinRoom called");
        playClickSound();
        openScene(event, "/fxml/JoinRoom.fxml");
    }

    @FXML
    private void handleStatistics(ActionEvent event) {
        playClickSound();
        openScene(event, "/fxml/Statistics.fxml");
    }

    @FXML
    private void handleExit(ActionEvent event) {
        playClickSound();
        NetworkSession.close();
        AudioManager.stopAllMusic();
        System.exit(0);
    }

    private void openScene(ActionEvent event, String resource) {
        System.out.println("Opening scene: " + resource);
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            if (root == null) {
                System.err.println("Resource not found: " + resource);
                return;
            }
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            ScreenConfig.setScene(stage, root);
        } catch (Exception ex) {
            System.err.println("Failed to load screen: " + resource + " - " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void playHoverSound(MouseEvent event) {
        AudioManager.playHoverSound();
    }

    private void playClickSound() {
        AudioManager.playClickSound();
    }
}
