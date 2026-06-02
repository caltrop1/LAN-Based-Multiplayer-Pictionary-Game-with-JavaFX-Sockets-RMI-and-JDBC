package controller;

import application.AudioManager;
import application.ScreenConfig;
import javafx.fxml.FXML;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.scene.ImageCursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import message.ChatMessage;
import message.ClearCanvasMessage;
import message.DrawMessage;
import message.GameStateMessage;
import message.Message;
import message.PlayerLeaveMessage;
import message.PlayerJoinMessage;
import message.PlayerListMessage;
import message.ServerInfoMessage;
import message.WordOptionsMessage;
import message.WordSelectedMessage;
import network.GameClient;
import network.NetworkSession;
import stats.StatsClient;
import stats.StatsService;

public class GameController {

    @FXML
    private Canvas drawCanvas;
    @FXML
    private Region canvasHost;
    @FXML
    private ColorPicker colorPicker;
    @FXML
    private Button eraserBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private Button guessBtn;
    @FXML
    private Button backToMenuBtn;
    @FXML
    private TextField guessField;
    @FXML
    private Label timerLabel;
    @FXML
    private Label serverInfoLabel;
    @FXML
    private Label drawerLabel;
    @FXML
    private Label roundStatusLabel;
    @FXML
    private Label wordDisplayLabel;
    @FXML
    private HBox wordOptionsBox;
    @FXML
    private Button wordOption1Btn;
    @FXML
    private Button wordOption2Btn;
    @FXML
    private Button wordOption3Btn;
    @FXML
    private Label guessStatusLabel;
    @FXML
    private Label player1Score;
    @FXML
    private Label player2Score;
    @FXML
    private Label player3Score;
    @FXML
    private Label player4Score;

    private GraphicsContext gc;
    private boolean eraserMode = false;
    private Color drawColor = Color.BLACK;
    private double lastX;
    private double lastY;
    private boolean resizingCanvas = false;
    private boolean replayingCanvas = false;
    private boolean isDrawer = false;
    private boolean roundActive = false;
    private String currentDrawer = "";
    private final List<DrawMessage> drawnSegments = new ArrayList<>();
    private final List<String> currentPlayers = new ArrayList<>();
    private final Map<String, Integer> latestScores = new LinkedHashMap<>();
    private int currentRoundNumber = 0;

    @FXML
    public void initialize() {
        AudioManager.playGameMusic();
        gc = drawCanvas.getGraphicsContext2D();
        clearCanvas();
        colorPicker.setValue(drawColor);
        colorPicker.setOnAction(e -> selectColor());
        eraserBtn.setOnAction(e -> toggleEraser());
        clearBtn.setOnAction(e -> requestClearCanvas());
        guessBtn.setOnAction(e -> submitGuess());
        wordOption1Btn.setOnAction(e -> selectWord(wordOption1Btn.getText()));
        wordOption2Btn.setOnAction(e -> selectWord(wordOption2Btn.getText()));
        wordOption3Btn.setOnAction(e -> selectWord(wordOption3Btn.getText()));

        drawCanvas.addEventHandler(MouseEvent.MOUSE_PRESSED, this::beginDraw);
        drawCanvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, this::draw);
        drawCanvas.setCursor(createBrushCursor());
        configureResponsiveCanvas();

        timerLabel.setText("Time: 01:00");
        serverInfoLabel.setText("Room: " + NetworkSession.getHostIp() + ":" + NetworkSession.getPort());
        drawerLabel.setText("Drawer: waiting");
        roundStatusLabel.setText("Waiting for host.");
        wordDisplayLabel.setText("Waiting for word...");
        setWordOptionsVisible(false);
        setTurnControls(false, false);
        guessStatusLabel.setText("Connected as " + NetworkSession.getUsername() + ".");
        clearPlayerLabels();
        setupNetworkListener();
    }

    private void selectColor() {
        drawColor = colorPicker.getValue();
        eraserMode = false;
        eraserBtn.setText("Eraser");
    }

    private void toggleEraser() {
        eraserMode = !eraserMode;
        eraserBtn.setText(eraserMode ? "Brush" : "Eraser");
    }

    private void clearCanvas() {
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, drawCanvas.getWidth(), drawCanvas.getHeight());
        gc.setStroke(drawColor);
        gc.setLineWidth(4);
    }

    private void requestClearCanvas() {
        if (!canDraw()) {
            guessStatusLabel.setText("Only the current drawer can clear the canvas.");
            return;
        }
        if (NetworkSession.getClient() != null) {
            sendMessage(new ClearCanvasMessage());
        } else {
            drawnSegments.clear();
            clearCanvas();
        }
    }

    private void beginDraw(MouseEvent event) {
        if (!canDraw()) {
            return;
        }
        lastX = normalizeX(event.getX());
        lastY = normalizeY(event.getY());
    }

    private void draw(MouseEvent event) {
        if (!canDraw()) {
            return;
        }
        double endX = normalizeX(event.getX());
        double endY = normalizeY(event.getY());
        DrawMessage message = new DrawMessage(lastX, lastY, endX, endY, colorToHex(drawColor), eraserMode);
        sendMessage(message);
        if (NetworkSession.getClient() == null) {
            drawSegment(message);
        }
        lastX = endX;
        lastY = endY;
    }

    private void submitGuess() {
        if (isDrawer) {
            guessStatusLabel.setText("You are drawing this round.");
            return;
        }
        if (!roundActive) {
            guessStatusLabel.setText("Wait for the drawer to choose a word.");
            return;
        }
        String guess = guessField.getText().trim();
        if (guess.isEmpty()) {
            guessStatusLabel.setText("Please enter a guess before submitting.");
            return;
        }
        sendMessage(new ChatMessage(NetworkSession.getUsername(), guess));
        guessField.clear();
    }

    private void selectWord(String word) {
        if (!isDrawer || word == null || word.trim().isEmpty()) {
            return;
        }
        sendMessage(new WordSelectedMessage(word));
        setWordOptionsVisible(false);
        guessStatusLabel.setText("Word selected. Start drawing.");
    }

    @FXML
    private void backToMenu(ActionEvent event) throws IOException {
        NetworkSession.setUiListener(null);
        saveMatchStatistics();
        NetworkSession.close();
        AudioManager.stopGameMusic();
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
                Platform.runLater(() -> guessStatusLabel.setText("Disconnected from server."));
            }
        });
    }

    private void handleMessage(Message message) {
        if (message instanceof DrawMessage) {
            drawSegment((DrawMessage) message);
        } else if (message instanceof ClearCanvasMessage) {
            drawnSegments.clear();
            clearCanvas();
        } else if (message instanceof PlayerListMessage) {
            updatePlayerList(((PlayerListMessage) message).getPlayers());
        } else if (message instanceof ServerInfoMessage) {
            ServerInfoMessage info = (ServerInfoMessage) message;
            serverInfoLabel.setText("Room: " + info.getHostIp() + ":" + info.getPort());
        } else if (message instanceof GameStateMessage) {
            updateGameState((GameStateMessage) message);
        } else if (message instanceof WordOptionsMessage) {
            showWordOptions((WordOptionsMessage) message);
        } else if (message instanceof ChatMessage) {
            ChatMessage chat = (ChatMessage) message;
            guessStatusLabel.setText(chat.getUsername() + ": " + chat.getText());
        } else if (message instanceof PlayerJoinMessage) {
            PlayerJoinMessage join = (PlayerJoinMessage) message;
            guessStatusLabel.setText(join.getUsername() + " joined the room.");
        } else if (message instanceof PlayerLeaveMessage) {
            PlayerLeaveMessage leave = (PlayerLeaveMessage) message;
            guessStatusLabel.setText(leave.getUsername() + " left the room.");
        }
    }

    private void drawSegment(DrawMessage message) {
        if (!replayingCanvas) {
            drawnSegments.add(message);
        }
        gc.setStroke(message.isEraser() ? Color.WHITE : Color.web(message.getColor()));
        gc.setLineWidth(message.isEraser() ? 20 : 4);
        gc.strokeLine(
                message.getStartX() * drawCanvas.getWidth(),
                message.getStartY() * drawCanvas.getHeight(),
                message.getEndX() * drawCanvas.getWidth(),
                message.getEndY() * drawCanvas.getHeight());
    }

    private void configureResponsiveCanvas() {
        drawCanvas.widthProperty().bind(canvasHost.widthProperty());
        drawCanvas.heightProperty().bind(canvasHost.heightProperty());

        ChangeListener<Number> resizeListener = (observable, oldValue, newValue) -> resizeCanvas();
        canvasHost.widthProperty().addListener(resizeListener);
        canvasHost.heightProperty().addListener(resizeListener);
        Platform.runLater(this::resizeCanvas);
    }

    private void resizeCanvas() {
        if (resizingCanvas || drawCanvas.getWidth() <= 0 || drawCanvas.getHeight() <= 0) {
            return;
        }
        resizingCanvas = true;
        clearCanvas();
        replayingCanvas = true;
        for (DrawMessage segment : drawnSegments) {
            drawSegment(segment);
        }
        replayingCanvas = false;
        resizingCanvas = false;
    }

    private double normalizeX(double x) {
        return clamp(x / Math.max(1, drawCanvas.getWidth()));
    }

    private double normalizeY(double y) {
        return clamp(y / Math.max(1, drawCanvas.getHeight()));
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private ImageCursor createBrushCursor() {
        int size = 24;
        WritableImage image = new WritableImage(size, size);
        PixelWriter writer = image.getPixelWriter();

        for (int i = 0; i < 14; i++) {
            int x = 5 + i;
            int y = 17 - i;
            writer.setColor(x, y, Color.BLACK);
            writer.setColor(x + 1, y, Color.BLACK);
            writer.setColor(x, y + 1, Color.WHITE);
        }

        writer.setColor(3, 19, Color.BLACK);
        writer.setColor(4, 19, Color.BLACK);
        writer.setColor(5, 18, Color.BLACK);
        writer.setColor(4, 20, Color.BLACK);

        return new ImageCursor(image, 4, 19);
    }

    private void sendMessage(Message message) {
        GameClient client = NetworkSession.getClient();
        if (client != null) {
            client.sendMessage(message);
        }
    }

    private void updatePlayerList(List<String> players) {
        Label[] labels = { player1Score, player2Score, player3Score, player4Score };
        currentPlayers.clear();
        currentPlayers.addAll(players);
        clearPlayerLabels();
        for (int i = 0; i < players.size() && i < labels.length; i++) {
            labels[i].setText(players.get(i));
        }
    }

    private void updateGameState(GameStateMessage state) {
        currentRoundNumber = state.getRoundNumber();
        currentDrawer = state.getCurrentDrawer();
        isDrawer = NetworkSession.getUsername() != null && NetworkSession.getUsername().equals(currentDrawer);
        roundActive = GameStateMessage.ROUND_ACTIVE.equals(state.getState());

        drawerLabel.setText(
                currentDrawer == null || currentDrawer.isEmpty() ? "Drawer: waiting" : "Drawer: " + currentDrawer);
        roundStatusLabel.setText(state.getRoundStatus());
        timerLabel.setText("Time: " + formatTime(state.getSecondsLeft()));

        if (isDrawer && roundActive) {
            wordDisplayLabel.setText("Your word: selected");
        } else if (state.getWordDisplay() == null || state.getWordDisplay().isEmpty()) {
            wordDisplayLabel.setText(isDrawer ? "Choose one word to draw." : "Waiting for drawer to choose a word.");
        } else {
            wordDisplayLabel.setText(state.getWordDisplay());
        }

        if (!GameStateMessage.CHOOSING_WORD.equals(state.getState())) {
            setWordOptionsVisible(false);
        }
        setTurnControls(isDrawer, roundActive);
        updateScores(state);
    }

    private void showWordOptions(WordOptionsMessage message) {
        if (!isDrawer) {
            return;
        }
        Button[] buttons = { wordOption1Btn, wordOption2Btn, wordOption3Btn };
        for (int i = 0; i < buttons.length; i++) {
            if (i < message.getOptions().size()) {
                buttons[i].setText(message.getOptions().get(i));
                buttons[i].setVisible(true);
                buttons[i].setManaged(true);
            } else {
                buttons[i].setVisible(false);
                buttons[i].setManaged(false);
            }
        }
        setWordOptionsVisible(true);
        wordDisplayLabel.setText("Choose a word to draw.");
        guessStatusLabel.setText("Pick one of the three words to start the round.");
    }

    private void updateScores(GameStateMessage state) {
        if (state.getScores().isEmpty()) {
            return;
        }
        Label[] labels = { player1Score, player2Score, player3Score, player4Score };
        latestScores.clear();
        latestScores.putAll(state.getScores());
        clearPlayerLabels();
        int index = 0;
        for (String player : state.getScores().keySet()) {
            if (index >= labels.length) {
                break;
            }
            String marker = player.equals(currentDrawer) ? " (drawing)" : "";
            labels[index].setText(player + marker + ": " + state.getScores().get(player) + " pts");
            index++;
        }
    }

    private void setTurnControls(boolean drawer, boolean active) {
        boolean drawingEnabled = drawer && active;
        colorPicker.setDisable(!drawingEnabled);
        eraserBtn.setDisable(!drawingEnabled);
        clearBtn.setDisable(!drawingEnabled);
        drawCanvas.setDisable(!drawingEnabled);

        boolean guessingEnabled = !drawer && active;
        guessField.setDisable(!guessingEnabled);
        guessBtn.setDisable(!guessingEnabled);
        guessField.setPromptText(drawer ? "Drawer cannot guess" : "Enter guess...");
    }

    private void setWordOptionsVisible(boolean visible) {
        wordOptionsBox.setVisible(visible);
        wordOptionsBox.setManaged(visible);
    }

    private boolean canDraw() {
        return isDrawer && roundActive;
    }

    private String formatTime(int seconds) {
        int safeSeconds = Math.max(0, seconds);
        return String.format("%02d:%02d", safeSeconds / 60, safeSeconds % 60);
    }

    private void saveMatchStatistics() {
        if (!NetworkSession.isHost() || currentPlayers.isEmpty()) {
            return;
        }

        try {
            StatsService service = StatsClient.getService();
            String winner = findWinner();
            StringBuilder summary = new StringBuilder();
            for (String player : currentPlayers) {
                boolean won = player.equalsIgnoreCase(winner);
                int score = latestScores.getOrDefault(player, 0);
                service.updatePlayerStats(player, score, currentRoundNumber, won, score);
                if (summary.length() > 0) {
                    summary.append(", ");
                }
                summary.append(player).append(": ").append(score);
            }
            service.saveMatchHistory(winner, summary.toString());
        } catch (Exception ex) {
            System.err.println("Could not save match statistics: " + ex.getMessage());
        }
    }

    private String findWinner() {
        String winner = currentPlayers.isEmpty() ? NetworkSession.getUsername() : currentPlayers.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (String player : currentPlayers) {
            int score = latestScores.getOrDefault(player, 0);
            if (score > bestScore) {
                bestScore = score;
                winner = player;
            }
        }
        return winner;
    }

    private void clearPlayerLabels() {
        player1Score.setText("Waiting...");
        player2Score.setText("Waiting...");
        player3Score.setText("Waiting...");
        player4Score.setText("Waiting...");
    }

    private String colorToHex(Color color) {
        int red = (int) Math.round(color.getRed() * 255);
        int green = (int) Math.round(color.getGreen() * 255);
        int blue = (int) Math.round(color.getBlue() * 255);
        return String.format("#%02X%02X%02X", red, green, blue);
    }
}
