package controller;

import java.io.IOException;
import application.AudioManager;
import application.ScreenConfig;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import message.GameStateMessage;
import message.Message;
import message.PlayerJoinMessage;
import message.PlayerLeaveMessage;
import message.PlayerListMessage;
import message.ServerInfoMessage;
import network.GameClient;
import network.NetworkSession;

public class LobbyController {
    @FXML
    private Label roomStatusLabel;
    @FXML
    private Label player1Label;
    @FXML
    private Label player2Label;
    @FXML
    private Label player3Label;
    @FXML
    private Label player4Label;
    @FXML
    private Button startGameBtn;
    @FXML
    private Button backToMenuBtn;

    @FXML
    public void initialize() {
        AudioManager.playMenuMusic();
        startGameBtn.setVisible(NetworkSession.isHost());
        startGameBtn.setManaged(NetworkSession.isHost());
        roomStatusLabel.setText("Lobby: " + NetworkSession.getHostIp() + ":" + NetworkSession.getPort());
        clearPlayerLabels();
        setupNetworkListener();
    }

    @FXML
    private void startGame() {
        startGameBtn.setDisable(true);
        roomStatusLabel.setText("Starting game...");
        sendMessage(new GameStateMessage(GameStateMessage.START_GAME));
    }

    @FXML
    private void backToMenu(ActionEvent event) throws IOException {
        NetworkSession.setUiListener(null);
        NetworkSession.close();
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/MainMenu.fxml"));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        ScreenConfig.setScene(stage, root);
    }

    private void setupNetworkListener() {
        NetworkSession.setUiListener(new GameClient.MessageListener() {
            @Override
            public void onMessage(Message message) {
                Platform.runLater(() -> handleMessage(message));
            }

            @Override
            public void onDisconnected() {
                Platform.runLater(() -> roomStatusLabel.setText("Disconnected from server."));
            }
        });
    }

    private void handleMessage(Message message) {
        if (message instanceof PlayerListMessage) {
            updatePlayers((PlayerListMessage) message);
        } else if (message instanceof ServerInfoMessage) {
            ServerInfoMessage info = (ServerInfoMessage) message;
            roomStatusLabel.setText("Lobby: " + info.getHostIp() + ":" + info.getPort());
        } else if (message instanceof PlayerJoinMessage) {
            roomStatusLabel.setText(((PlayerJoinMessage) message).getUsername() + " joined the lobby.");
        } else if (message instanceof PlayerLeaveMessage) {
            roomStatusLabel.setText(((PlayerLeaveMessage) message).getUsername() + " left the lobby.");
        } else if (message instanceof GameStateMessage) {
            GameStateMessage state = (GameStateMessage) message;
            if (GameStateMessage.GAME_STARTED.equals(state.getState())
                    || GameStateMessage.CHOOSING_WORD.equals(state.getState())
                    || GameStateMessage.ROUND_ACTIVE.equals(state.getState())) {
                openGame();
            }
        }
    }

    private void updatePlayers(PlayerListMessage message) {
        Label[] labels = { player1Label, player2Label, player3Label, player4Label };
        clearPlayerLabels();
        for (int i = 0; i < message.getPlayers().size() && i < labels.length; i++) {
            labels[i].setText((i + 1) + ". " + message.getPlayers().get(i));
        }
    }

    private void clearPlayerLabels() {
        player1Label.setText("");
        player2Label.setText("");
        player3Label.setText("");
        player4Label.setText("");
    }

    private void openGame() {
        try {
            NetworkSession.setUiListener(null);
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/Game.fxml"));
            Stage stage = (Stage) roomStatusLabel.getScene().getWindow();
            ScreenConfig.setScene(stage, root);
        } catch (IOException ex) {
            roomStatusLabel.setText("Game started, but the game screen could not open: " + ex.getMessage());
        }
    }

    private void sendMessage(Message message) {
        GameClient client = NetworkSession.getClient();
        if (client != null) {
            client.sendMessage(message);
        }
    }
}
