package stats;

import java.io.Serializable;

public class PlayerStats implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final int gamesPlayed;
    private final int wins;
    private final int totalScore;
    private final int totalRounds;
    private final int bestScore;

    public PlayerStats(String username, int gamesPlayed, int wins, int totalScore) {
        this(username, gamesPlayed, wins, totalScore, 0, 0);
    }

    public PlayerStats(String username, int gamesPlayed, int wins, int totalScore, int totalRounds) {
        this(username, gamesPlayed, wins, totalScore, totalRounds, 0);
    }

    public PlayerStats(String username, int gamesPlayed, int wins, int totalScore, int totalRounds, int bestScore) {
        this.username = username;
        this.gamesPlayed = gamesPlayed;
        this.wins = wins;
        this.totalScore = totalScore;
        this.totalRounds = totalRounds;
        this.bestScore = bestScore;
    }

    public String getUsername() {
        return username;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public int getWins() {
        return wins;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public int getTotalRounds() {
        return totalRounds;
    }

    public double getAverageScorePerRound() {
        return totalRounds > 0 ? (double) totalScore / totalRounds : 0;
    }

    public int getBestScore() {
        return bestScore;
    }
}
