package stats;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.List;

public class StatsServiceImpl extends UnicastRemoteObject implements StatsService {
    private static final long serialVersionUID = 1L;

    private final StatsDatabase database;

    public StatsServiceImpl() throws RemoteException, SQLException {
        database = new StatsDatabase();
    }

    @Override
    public boolean isUsernameTaken(String username) throws RemoteException {
        try {
            return database.isUsernameTaken(cleanUsername(username));
        } catch (SQLException ex) {
            throw new RemoteException("Could not check username.", ex);
        }
    }

    @Override
    public boolean registerPlayer(String username) throws RemoteException {
        try {
            return database.registerPlayer(cleanUsername(username));
        } catch (SQLException ex) {
            throw new RemoteException("Could not register player.", ex);
        }
    }

    @Override
    public void updatePlayerStats(String username, int score, int roundsPlayed, boolean winner, int bestScore)
            throws RemoteException {
        try {
            database.updatePlayerStats(username, score, roundsPlayed, winner, bestScore);
        } catch (SQLException ex) {
            throw new RemoteException("Could not update player stats.", ex);
        }
    }

    @Override
    public List<PlayerStats> getLeaderboard() throws RemoteException {
        try {
            return database.getLeaderboard();
        } catch (SQLException ex) {
            throw new RemoteException("Could not load leaderboard.", ex);
        }
    }

    @Override
    public void saveMatchHistory(String winner, String scoreSummary) throws RemoteException {
        try {
            database.saveMatchHistory(cleanUsername(winner), scoreSummary == null ? "" : scoreSummary);
        } catch (SQLException ex) {
            throw new RemoteException("Could not save match history.", ex);
        }
    }

    private String cleanUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return "Player";
        }
        return username.trim();
    }
}
