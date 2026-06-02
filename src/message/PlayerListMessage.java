package message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlayerListMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final List<String> players;

    public PlayerListMessage(List<String> players) {
        this.players = new ArrayList<>(players);
    }

    public List<String> getPlayers() {
        return Collections.unmodifiableList(players);
    }
}
