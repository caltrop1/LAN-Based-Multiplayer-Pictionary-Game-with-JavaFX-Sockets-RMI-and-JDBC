package controller;

import java.io.IOException;
import java.net.SocketTimeoutException;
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
import network.NetworkSession;
import stats.StatsClient;
import stats.StatsService;

public class JoinRoomController {

    @FXML
    private TextField hostField;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField portField;
    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        portField.setText("7777");
    }

    @FXML
    private void joinRoom(ActionEvent event) {
        String host = hostField.getText().trim();
        String username = usernameField.getText().trim();
        String portText = portField.getText().trim();
        if (host.isEmpty()) {
            statusLabel.setText("Please enter the host's local IP address.");
            return;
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
        statusLabel.setText("Connecting to " + host + ":" + port + "...");
        String finalUsername = username;

        Thread thread = new Thread(() -> {
            try {
                StatsClient.setHost(host);
                StatsService statsService = StatsClient.getService();
                boolean isExisting = statsService.isUsernameTaken(finalUsername);
                if (!isExisting) {
                    statsService.registerPlayer(finalUsername);
                    Platform.runLater(() -> statusLabel.setText("Joining as " + finalUsername + "..."));
                } else {
                    Platform.runLater(() -> statusLabel.setText("Using existing player profile."));
                }

                GameClient client = new GameClient(host, port, finalUsername, NetworkSession.forwardingListener());
                client.connect();
                NetworkSession.join(client, finalUsername, host, port);
                Platform.runLater(() -> openLobby(event));
            } catch (SocketTimeoutException ex) {
                Platform.runLater(() -> statusLabel.setText("IP not found or host not responding."));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText("Could not connect to host."));
            }
        }, "JoinRoom-Thread");
        thread.setDaemon(true);
        thread.start();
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

    private void openLobby(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/Lobby.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            ScreenConfig.setScene(stage, root);
        } catch (IOException ex) {
            statusLabel.setText("Connected, but could not open lobby screen: " + ex.getMessage());
        }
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
}
