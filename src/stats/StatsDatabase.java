package stats;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class StatsDatabase {
    private static final String DB_URL = "jdbc:sqlite:pictomania_stats.db";

    public StatsDatabase() throws SQLException {
        loadDriver();
        initialize();
    }

    private void loadDriver() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("SQLite JDBC driver was not found.", ex);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initialize() throws SQLException {
        try (Connection connection = connect();
                Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS Players ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "username TEXT UNIQUE NOT NULL,"
                            + "games_played INTEGER NOT NULL DEFAULT 0,"
                            + "total_score INTEGER NOT NULL DEFAULT 0,"
                            + "total_rounds INTEGER NOT NULL DEFAULT 0,"
                            + "wins INTEGER NOT NULL DEFAULT 0,"
                            + "best_score INTEGER NOT NULL DEFAULT 0"
                            + ")");
            try {
                statement.executeUpdate("ALTER TABLE Players ADD COLUMN total_rounds INTEGER NOT NULL DEFAULT 0");
            } catch (SQLException e) {
                // Column already exists
            }
            try {
                statement.executeUpdate("ALTER TABLE Players ADD COLUMN best_score INTEGER NOT NULL DEFAULT 0");
            } catch (SQLException e) {
                // Column already exists
            }
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS MatchHistory ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "match_date TEXT NOT NULL,"
                            + "winner TEXT NOT NULL,"
                            + "score_summary TEXT NOT NULL"
                            + ")");
        }
    }

    public synchronized boolean isUsernameTaken(String username) throws SQLException {
        String sql = "SELECT 1 FROM Players WHERE LOWER(username) = LOWER(?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public synchronized boolean registerPlayer(String username) throws SQLException {
        if (isUsernameTaken(username)) {
            return false;
        }

        String sql = "INSERT INTO Players(username) VALUES(?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.executeUpdate();
            return true;
        }
    }

    public synchronized void updatePlayerStats(String username, int score, int roundsPlayed, boolean winner,
            int bestScore)
            throws SQLException {
        String sql = "UPDATE Players SET games_played = games_played + 1, "
                + "total_score = total_score + ?, total_rounds = total_rounds + ?, wins = wins + ?, "
                + "best_score = MAX(best_score, ?) WHERE username = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, score);
            statement.setInt(2, roundsPlayed);
            statement.setInt(3, winner ? 1 : 0);
            statement.setInt(4, bestScore);
            statement.setString(5, username);
            statement.executeUpdate();
        }
    }

    public synchronized List<PlayerStats> getLeaderboard() throws SQLException {
        String sql = "SELECT username, games_played, wins, total_score, total_rounds, best_score "
                + "FROM Players ORDER BY best_score DESC, total_score DESC, username ASC";
        List<PlayerStats> leaderboard = new ArrayList<>();
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                leaderboard.add(new PlayerStats(
                        resultSet.getString("username"),
                        resultSet.getInt("games_played"),
                        resultSet.getInt("wins"),
                        resultSet.getInt("total_score"),
                        resultSet.getInt("total_rounds"),
                        resultSet.getInt("best_score")));
            }
        }
        return leaderboard;
    }

    public synchronized void saveMatchHistory(String winner, String scoreSummary) throws SQLException {
        String sql = "INSERT INTO MatchHistory(match_date, winner, score_summary) "
                + "VALUES(datetime('now', 'localtime'), ?, ?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, winner);
            statement.setString(2, scoreSummary);
            statement.executeUpdate();
        }
    }
}
