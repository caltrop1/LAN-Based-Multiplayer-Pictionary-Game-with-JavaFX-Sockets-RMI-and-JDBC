package message;

public class PlayerLeaveMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final String username;

    public PlayerLeaveMessage(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
