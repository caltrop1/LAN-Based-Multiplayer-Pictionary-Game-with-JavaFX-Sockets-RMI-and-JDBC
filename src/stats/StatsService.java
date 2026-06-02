package stats;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface StatsService extends Remote {
    boolean isUsernameTaken(String username) throws RemoteException;

    boolean registerPlayer(String username) throws RemoteException;

    void updatePlayerStats(String username, int score, int roundsPlayed, boolean winner, int bestScore)
            throws RemoteException;

    List<PlayerStats> getLeaderboard() throws RemoteException;

    void saveMatchHistory(String winner, String scoreSummary) throws RemoteException;
}
