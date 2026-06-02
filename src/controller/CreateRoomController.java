package controller;

import java.io.IOException;
import application.ScreenConfig;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import network.GameClient;
import network.GameServer;
import network.NetworkSession;
import stats.StatsClient;
import stats.StatsServer;
import stats.StatsService;

public class CreateRoomController {

    @FXML
    private TextField roomNameField;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField portField;
    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        portField.setText("7777");
        roomNameField.setText("My Room");
    }

    @FXML
    private void startServer(ActionEvent event) {
        String roomName = roomNameField.getText().trim();
        String username = usernameField.getText().trim();
        String portText = portField.getText().trim();
        if (roomName.isEmpty()) {
            roomNameField.setText("My Room");
        }
        if (username.isEmpty()) {
            statusLabel.setText("Please enter a username.");
            return;
        }
        int port = parsePort(portText);
        if (port == -1) {
            statusLabel.setText("Please enter a valid port number.");
            return;
        }

        NetworkSession.close();
        statusLabel.setText("Starting server...");
        String finalUsername = username;

        Thread thread = new Thread(() -> {
            GameServer server = null;
            try {
                server = new GameServer(port);
                server.start();
                StatsServer.start(server.getHostIp());
                StatsClient.setHost("127.0.0.1");

                StatsService statsService = StatsClient.getService();
                boolean isExisting = statsService.isUsernameTaken(finalUsername);
                if (!isExisting) {
                    statsService.registerPlayer(finalUsername);
                } else {
                    Platform.runLater(() -> statusLabel.setText("Using existing player profile."));
                }

                GameClient client = new GameClient("127.0.0.1", port, finalUsername,
                        NetworkSession.forwardingListener());
                client.connect();

                NetworkSession.startHost(server, client, finalUsername, server.getHostIp(), port);
                Platform.runLater(() -> openScene(event, "/fxml/Lobby.fxml"));
            } catch (Exception ex) {
                if (server != null) {
                    server.stop();
                }
                Platform.runLater(() -> {
                    statusLabel.setText("Could not start server: " + ex.getMessage());
                });
            }
        }, "StartServer-Thread");
        thread.setDaemon(true);
        thread.start();
    }

    private int parsePort(String portText) {
        if (portText == null || portText.trim().isEmpty()) {
            portField.setText("7777");
            return 7777;
        }
        try {
            int port = Integer.parseInt(portText.trim());
            if (port < 1 || port > 65535) {
                return -1;
            }
            return port;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    @FXML
    private void backToMenu(ActionEvent event) throws IOException {
        loadMenu(event);
    }

    private void loadMenu(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/MainMenu.fxml"));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        ScreenConfig.setScene(stage, root);
    }

    private void openScene(ActionEvent event, String resource) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            ScreenConfig.setScene(stage, root);
        } catch (IOException ex) {
            System.err.println("Failed to load screen: " + resource + " - " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
