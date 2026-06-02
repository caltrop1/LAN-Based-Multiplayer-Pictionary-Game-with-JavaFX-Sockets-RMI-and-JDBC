package message;

public class PlayerJoinMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final String username;

    public PlayerJoinMessage(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
