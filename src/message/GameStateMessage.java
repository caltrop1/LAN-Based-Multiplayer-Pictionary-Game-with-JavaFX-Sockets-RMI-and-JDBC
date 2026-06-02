package message;

import java.util.LinkedHashMap;
import java.util.Map;

public class GameStateMessage extends Message {
    private static final long serialVersionUID = 1L;

    public static final String START_GAME = "START_GAME";
    public static final String GAME_STARTED = "GAME_STARTED";
    public static final String CHOOSING_WORD = "CHOOSING_WORD";
    public static final String ROUND_ACTIVE = "ROUND_ACTIVE";
    public static final String ROUND_ENDED = "ROUND_ENDED";

    private final String state;
    private final String currentDrawer;
    private final String roundStatus;
    private final String wordDisplay;
    private final int secondsLeft;
    private final int roundNumber;
    private final Map<String, Integer> scores;

    public GameStateMessage(String state) {
        this(state, "", "", "", 0, 0, new LinkedHashMap<>());
    }

    public GameStateMessage(String state, String currentDrawer, String roundStatus, String wordDisplay,
            int secondsLeft, int roundNumber, Map<String, Integer> scores) {
        this.state = state;
        this.currentDrawer = currentDrawer == null ? "" : currentDrawer;
        this.roundStatus = roundStatus == null ? "" : roundStatus;
        this.wordDisplay = wordDisplay == null ? "" : wordDisplay;
        this.secondsLeft = secondsLeft;
        this.roundNumber = roundNumber;
        this.scores = new LinkedHashMap<>(scores);
    }

    public String getState() {
        return state;
    }

    public String getCurrentDrawer() {
        return currentDrawer;
    }

    public String getRoundStatus() {
        return roundStatus;
    }

    public String getWordDisplay() {
        return wordDisplay;
    }

    public int getSecondsLeft() {
        return secondsLeft;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public Map<String, Integer> getScores() {
        return new LinkedHashMap<>(scores);
    }
}
