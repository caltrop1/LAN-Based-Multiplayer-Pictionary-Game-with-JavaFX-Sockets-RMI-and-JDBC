package controller;

import java.util.List;

import application.ScreenConfig;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import stats.PlayerStats;
import stats.StatsClient;
import stats.StatsService;

public class StatisticsController {
    @FXML
    private TableView<PlayerStats> leaderboardTable;
    @FXML
    private TableColumn<PlayerStats, String> usernameColumn;
    @FXML
    private TableColumn<PlayerStats, Number> gamesColumn;
    @FXML
    private TableColumn<PlayerStats, Number> winsColumn;
    @FXML
    private TableColumn<PlayerStats, Number> scoreColumn;
    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        usernameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getUsername()));
        gamesColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().getGamesPlayed()));
        winsColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().getWins()));
        scoreColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().getBestScore()));
        loadLeaderboard();
    }

    private void loadLeaderboard() {
        statusLabel.setText("Loading leaderboard from " + StatsClient.getHost() + "...");
        Thread thread = new Thread(() -> {
            try {
                StatsService service = StatsClient.getService();
                List<PlayerStats> leaderboard = service.getLeaderboard();
                Platform.runLater(() -> {
                    leaderboardTable.getItems().setAll(leaderboard);
                    statusLabel.setText(leaderboard.isEmpty()
                            ? "No registered players yet."
                            : "Leaderboard loaded.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(
                        "Could not load leaderboard. Start or join a host first."));
            }
        }, "LoadLeaderboard-Thread");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void refreshLeaderboard(ActionEvent event) {
        loadLeaderboard();
    }

    @FXML
    private void backToMenu(ActionEvent event) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/MainMenu.fxml"));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        ScreenConfig.setScene(stage, root);
    }
}
