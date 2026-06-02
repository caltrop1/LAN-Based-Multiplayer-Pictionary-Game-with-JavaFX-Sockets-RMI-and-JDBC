package message;

public class ChatMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String text;

    public ChatMessage(String username, String text) {
        this.username = username;
        this.text = text;
    }

    public String getUsername() {
        return username;
    }

    public String getText() {
        return text;
    }
}
